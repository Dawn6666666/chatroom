package com.example.demo.controller.file;

import com.example.demo.service.FileUploadService;
import com.example.demo.service.FileUploadService.UploadResult;
import com.example.demo.service.RoomService;
import com.example.demo.service.UploadFailedException;
import com.example.demo.token.TokenUtil;
import com.example.demo.utils.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequiredArgsConstructor
public class FileUploadController {
    private final FileUploadService files;
    private final RoomService rooms;

    @PostMapping("/file/upload")
    public Result<UploadResult> uploadAttachment(@RequestAttribute(TokenUtil.USER_ID) long uid,
                                                 @RequestParam MultipartFile file, @RequestParam int roomId) {
        if (!rooms.isMember(uid, roomId)) {
            return Result.error("403", "请先加入群聊");
        }
        return Result.success(files.upload(file, uid, roomId));
    }

    // 前端上传头像时使用这个路径拼写。
    @PostMapping("/update/avactar")
    public Result<UploadResult> updateAvatar(@RequestAttribute(TokenUtil.USER_ID) long uid,
                                             @RequestParam("file") MultipartFile file) {
        return Result.success(files.updateAvatar(file, uid));
    }

    @ExceptionHandler(UploadFailedException.class)
    public Result<Void> uploadFailed() {
        return Result.error("9999", "您的网络有问题请稍后重试");
    }
}
