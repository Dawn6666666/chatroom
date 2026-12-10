package com.example.demo.service;

public class UploadFailedException extends RuntimeException {
    UploadFailedException(Throwable cause) {
        super(cause);
    }
}
