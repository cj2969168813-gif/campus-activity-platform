package com.example.admin.common;

public class BusinessException extends BaseException {
    public BusinessException(String message) {
        super(400, message);
    }
}
