package com.example.wallet.exception;
import com.example.wallet.dto.ApiDtos.ErrorResponse; import org.springframework.http.*; import org.springframework.web.bind.MethodArgumentNotValidException; import org.springframework.web.bind.annotation.*; import org.springframework.http.converter.HttpMessageNotReadableException;
@RestControllerAdvice public class ApiExceptionHandler {
 @ExceptionHandler(WalletException.class) ResponseEntity<ErrorResponse> wallet(WalletException e){return ResponseEntity.status(e.getStatus()).body(new ErrorResponse(e.getMessage()));}
 @ExceptionHandler({MethodArgumentNotValidException.class,HttpMessageNotReadableException.class}) ResponseEntity<ErrorResponse> invalid(Exception e){return ResponseEntity.badRequest().body(new ErrorResponse("Request contains invalid or missing values"));}
 @ExceptionHandler(Exception.class) ResponseEntity<ErrorResponse> unexpected(Exception e){return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(new ErrorResponse("Unexpected server error"));}
}
