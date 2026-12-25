package com.SoleHub.Order_Service.exception;

public class OrderConflictException extends RuntimeException {
    public OrderConflictException(String message) { super(message); }
}
