package com.example.demo.service;

import com.example.demo.config.MinioProperties;
import com.example.demo.domain.FileData;
import com.example.demo.domain.RoomFiles;
import com.example.demo.domain.Rooms;
import com.example.demo.repository.FileDataDao;
import com.example.demo.repository.RoomsDao;
import com.example.demo.repository.RoomsFileDao;
import com.example.demo.repository.UserDao;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.minio.BucketExistsArgs;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.StatObjectArgs;
import io.minio.http.Method;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * 文件与头像上传服务：负责将文件存入 MinIO 对象存储，并在事务中记录文件元数据与群聊归属。
 */
/**
 * 文件存储服务：基于 MinIO 实现群聊附件与用户头像的上传、预签名下载链接生成及数据库记录。
 */
@Service
@RequiredArgsConstructor
public class FileUploadService {
    private static final Logger logger = LoggerFactory.getLogger(FileUploadService.class);
    private final MinioProperties storage;
    private final MinioClient minio;
    private final FileDataDao files;
    private final UserDao users;
    private final RoomsDao rooms;
    private final RoomsFileDao roomFiles;
    private final TransactionTemplate transactions;

    /**
     * 上传群聊附件：先上传至 MinIO 获取预签名预览地址，再写入文件元数据与群聊关联记录。
     */
    public UploadResult upload(MultipartFile file, long userId, int roomId) {
        try {
            String url = store(file);
            // 文件传完后再写数据库，文件资料和群聊关联一起保存。
            transactions.executeWithoutResult(status -> saveRoomFile(file, userId, roomId, url));
            return new UploadResult(url, file.getContentType(), file.getOriginalFilename(), userId, roomId);
        } catch (Exception e) {
            logger.warn("Could not upload room attachment", e);
            throw new UploadFailedException(e);
        }
    }

    /**
     * 上传并更新当前用户的头像地址。
     */
    public UploadResult updateAvatar(MultipartFile file, long userId) {
        try {
            String url = store(file);
            // 头像地址写在用户资料里，之后发送消息时也会读取这个地址。
            users.updateAvatarUrl(userId, url);
            return new UploadResult(url, file.getContentType(), file.getOriginalFilename(), userId, null);
        } catch (Exception e) {
            logger.warn("Could not upload user avatar", e);
            throw new UploadFailedException(e);
        }
    }

    private String store(MultipartFile file) throws Exception {
        String bucket = storage.getBucketName();
        // 第一次上传时，如果存放文件的桶还没建好，就用配置里的名字创建它。
        if (!minio.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
            minio.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
        }

        String date = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        // 在原文件名前加随机编号，同名文件也能分别保存。
        String uuid = UUID.randomUUID().toString().replace("-", "");
        String objectName = date + "/" + uuid + file.getOriginalFilename();
        try (InputStream input = file.getInputStream()) {
            minio.putObject(PutObjectArgs.builder()
                    .bucket(bucket)
                    .object(objectName)
                    .contentType(FileContentType.fromFilename(objectName))
                    .stream(input, file.getSize(), -1)
                    .build());
        }
        return previewUrl(bucket, objectName);
    }

    private String previewUrl(String bucket, String objectName) {
        try {
            minio.statObject(StatObjectArgs.builder().bucket(bucket).object(objectName).build());
            // 浏览器使用这个临时链接直接向 MinIO 下载文件。
            GetPresignedObjectUrlArgs.Builder arguments = GetPresignedObjectUrlArgs.builder()
                    .method(Method.GET).bucket(bucket).object(objectName);
            Integer expiry = storage.getPreviewExpiry();
            if (expiry != null) {
                arguments.expiry(expiry, TimeUnit.HOURS);
            }
            return minio.getPresignedObjectUrl(arguments.build());
        } catch (Exception e) {
            logger.warn("Could not generate MinIO preview URL", e);
            return null;
        }
    }

    private void saveRoomFile(MultipartFile file, long userId, int roomId, String url) {
        Rooms room = rooms.findById(roomId).orElseThrow();
        FileData metadata = new FileData();
        metadata.setUid(users.findByUid(userId));
        metadata.setFileName(file.getOriginalFilename());
        metadata.setFileType(file.getContentType());
        metadata.setFilePath(url);
        metadata.setUploadedAt(new Date());
        metadata.setStatus("active");

        // 文件信息和群聊归属分开保存。发附件消息时会用这条关联确认它属于哪个群。
        RoomFiles attachment = new RoomFiles();
        attachment.setRoomId(room);
        attachment.setFileId(files.save(metadata));
        roomFiles.save(attachment);
    }

    // 只有群聊附件的响应里会带上群聊 ID。
    public record UploadResult(String fileUrl, String fileType, String fileName, long userId,
                               @JsonInclude(JsonInclude.Include.NON_NULL) Integer roomId) {}
}
