package com.hireflow.dto;

public class ApiResponse<T> {

    private boolean success;
    private String message;
    private T data;

    // Constructor for success responses with data and message
    public ApiResponse(boolean success, String message, T data) {
        this.success = success;
        this.message = message;
        this.data = data;
    }

    // Constructor for success responses with just data (default message)
    public ApiResponse(boolean success, T data) {
        this.success = success;
        this.message = "Success";
        this.data = data;
    }

    // Getters and Setters
    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public T getData() {
        return data;
    }

    public void setData(T data) {
        this.data = data;
    }
}