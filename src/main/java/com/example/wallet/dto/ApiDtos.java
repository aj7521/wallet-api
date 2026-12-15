package com.example.wallet.dto;
import jakarta.validation.constraints.*;
public final class ApiDtos { private ApiDtos(){} public record AccountResponse(long accountId,long balance){} public record AmountRequest(@NotNull @Positive Long amount){} public record TransferRequest(@NotNull @Positive Long fromAccountId,@NotNull @Positive Long toAccountId,@NotNull @Positive Long amount){} public record TransferResponse(long transferId,long fromAccountId,long toAccountId,long amount){} public record ErrorResponse(String error){} }
