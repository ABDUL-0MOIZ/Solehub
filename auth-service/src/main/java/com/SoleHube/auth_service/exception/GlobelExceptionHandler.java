package com.SoleHube.auth_service.exception;

import com.SoleHube.auth_service.dto.ErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.HashMap;

@RestControllerAdvice
public class GlobelExceptionHandler {
    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<?> handelRunTimeException(RuntimeException ex){
        ErrorResponse errorResponse=new ErrorResponse(
                HttpStatus.CONFLICT.value(),ex.getMessage(),new HashMap<>(),
                LocalDateTime.now()
        );
        return new ResponseEntity<>(errorResponse,HttpStatus.CONFLICT);
    }
}
