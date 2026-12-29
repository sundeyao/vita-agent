package com.vita.agent.common;

import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.async.AsyncRequestNotUsableException;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class})
    ResponseEntity<Result<Void>> invalidRequest() {
        return ResponseEntity.badRequest().body(Result.error(400, "请检查请求格式、会话 ID 与消息长度"));
    }

    @ExceptionHandler(AsyncRequestNotUsableException.class)
    void disconnected() {
        // 浏览器已断开，响应不可再写。
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<Result<Void>> unexpected() {
        return ResponseEntity.internalServerError().body(Result.error(500, "服务暂不可用，请检查数据库与服务配置"));
    }
}
