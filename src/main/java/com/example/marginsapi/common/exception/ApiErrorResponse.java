package com.example.marginsapi.common.exception;

public record ApiErrorResponse(int status, String error, String message) {
}
