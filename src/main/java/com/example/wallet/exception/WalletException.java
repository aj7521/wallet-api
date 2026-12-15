package com.example.wallet.exception;
import org.springframework.http.HttpStatus;
public class WalletException extends RuntimeException { private final HttpStatus status; public WalletException(HttpStatus status,String message){super(message);this.status=status;} public HttpStatus getStatus(){return status;} public static WalletException notFound(){return new WalletException(HttpStatus.NOT_FOUND,"Account not found");} public static WalletException conflict(String message){return new WalletException(HttpStatus.CONFLICT,message);} }
