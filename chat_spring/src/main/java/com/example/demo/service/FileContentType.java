package com.example.demo.service;

import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;

final class FileContentType {
    private FileContentType() {}

    // 根据文件扩展名告诉浏览器如何打开下载的文件。
    static String fromFilename(String filename) {
        String extension = filename.substring(filename.lastIndexOf('.') + 1).toLowerCase();
        return switch (extension) {
            case "", "default" -> "application/octet-stream";
            case "png" -> "image/png";
            case "jpeg", "jpg" -> "image/jpeg";
            case "gif" -> "image/gif";
            case "doc" -> "application/msword";
            case "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case "pdf" -> "application/pdf";
            case "mp4" -> "video/mp4";
            case "avi" -> "video/x-msvideo";
            case "mov" -> "video/quicktime";
            case "mkv" -> "video/x-matroska";
            case "webm" -> "video/webm";
            case "flv" -> "video/x-flv";
            case "wmv" -> "video/x-ms-wmv";
            case "ogg" -> "video/ogg";
            case "ico" -> "image/x-icon";
            // 常见后缀由 Spring 识别，未知后缀按普通二进制文件下载。
            default -> MediaTypeFactory.getMediaType(filename)
                    .map(MediaType::toString)
                    .orElse(MediaType.APPLICATION_OCTET_STREAM_VALUE);
        };
    }
}
