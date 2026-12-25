package com.SoleHub.Order_Service.exception;

public class DownstreamServiceException extends RuntimeException {
    public DownstreamServiceException(String message, Throwable cause) { super(message, cause); }
}
