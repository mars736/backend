package edu.t43.exception;

public class BusinessException extends RuntimeException {
    final int code;

    public BusinessException(int code, String message) {
        super(message);
        this.code = code;
    }
}
