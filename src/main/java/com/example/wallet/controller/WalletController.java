package com.example.wallet.controller;
import com.example.wallet.dto.ApiDtos.*; import com.example.wallet.service.WalletService; import jakarta.validation.Valid; import org.springframework.http.HttpStatus; import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api") public class WalletController {
 private final WalletService service; public WalletController(WalletService service){this.service=service;}
 @PostMapping("/accounts") @ResponseStatus(HttpStatus.CREATED) public AccountResponse create(){return service.createAccount();}
 @PostMapping("/accounts/{id}/deposit") public AccountResponse deposit(@PathVariable long id,@Valid @RequestBody AmountRequest request){return service.deposit(id,request.amount());}
 @GetMapping("/accounts/{id}/balance") public AccountResponse balance(@PathVariable long id){return service.balance(id);}
 @PostMapping("/transfers") public TransferResponse transfer(@Valid @RequestBody TransferRequest request){return service.transfer(request.fromAccountId(),request.toAccountId(),request.amount());}
}
