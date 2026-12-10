package com.example.demo.utils;

// code 表示本次操作的结果，msg 给前端显示，data 携带返回的数据。
// code 是响应内容里的状态，HTTP 状态由接口或拦截器设置。
public record Result<T>(String code, String msg, T data) {
    public static <T> Result<T> success(T data) {
        return success(data, "成功");
    }

    public static <T> Result<T> success(T data, String msg) {
        return new Result<>("200", msg, data);
    }

    public static <T> Result<T> error(String code, String msg) {
        return new Result<>(code, msg, null);
    }
}
