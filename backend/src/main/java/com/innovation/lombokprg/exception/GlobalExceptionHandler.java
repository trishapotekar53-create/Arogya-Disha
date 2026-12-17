package com.innovation.lombokprg.exception;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;

@RestControllerAdvice
public class GlobalExceptionHandler {
	
	@ExceptionHandler(ResourceNotFoundException.class)
	public ResponseEntity<Map<String,Object>> handleResourceNotFoundError(ResourceNotFoundException ex)
	{
		Map<String,Object> m=new HashMap<>();
		m.put("message", ex.getMessage());
		m.put("timestamp", LocalDateTime.now());
		m.put("status", HttpStatus.NOT_FOUND.value());
		return new ResponseEntity<>(m, HttpStatus.NOT_FOUND);
	}

	@ExceptionHandler(ForbiddenException.class)
	public ResponseEntity<Map<String,Object>> handleForbidden(ForbiddenException ex)
	{
		Map<String,Object> m=new HashMap<>();
		m.put("message", ex.getMessage());
		m.put("timestamp", LocalDateTime.now());
		m.put("status", HttpStatus.FORBIDDEN.value());
		return new ResponseEntity<>(m, HttpStatus.FORBIDDEN);
	}

	@ExceptionHandler(IllegalArgumentException.class)
	public ResponseEntity<Map<String,Object>> handleBadRequest(IllegalArgumentException ex)
	{
		Map<String,Object> m=new HashMap<>();
		m.put("message", ex.getMessage());
		m.put("timestamp", LocalDateTime.now());
		m.put("status", HttpStatus.BAD_REQUEST.value());
		return new ResponseEntity<>(m, HttpStatus.BAD_REQUEST);
	}
	
	 @ExceptionHandler(ConstraintViolationException.class)
	    public ResponseEntity<Map<String, Object>> handleConstraintError(ConstraintViolationException ex) {
	        Map<String, Object> response = new HashMap<>();
	          // Collect all validation error messages
	        Map<String, String> errors = ex.getConstraintViolations()
	                .stream()
	                .collect(Collectors.toMap(
	                        v -> v.getPropertyPath().toString(),  // which field failed
	                        ConstraintViolation::getMessage,      // validation message
	                        (msg1, msg2) -> msg1                  // handle duplicate keys
	                ));
	       
	        response.put("status", HttpStatus.BAD_REQUEST.value());
	        response.put("errors", errors);
	        response.put("message", "Validation failed");
	        response.put("timestamp", LocalDateTime.now());
	        return new ResponseEntity<>(response, HttpStatus.BAD_REQUEST);
	    }
	 
	@ExceptionHandler(Exception.class)
	public ResponseEntity<Map<String,Object>> handleError(Exception ex)
	{
		Map<String,Object> m=new HashMap<>();
		m.put("message", ex.getMessage());
		m.put("timestamp", LocalDateTime.now());
		m.put("status", HttpStatus.INTERNAL_SERVER_ERROR.value());
		return new ResponseEntity<>(m, HttpStatus.INTERNAL_SERVER_ERROR);
	}
}