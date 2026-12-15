package com.example.wallet.service;
import com.example.wallet.dto.ApiDtos.*; import com.example.wallet.entity.*; import com.example.wallet.exception.WalletException; import com.example.wallet.repository.*; import org.springframework.beans.factory.ObjectProvider; import org.springframework.http.HttpStatus; import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional; import java.util.*;
@Service public class WalletService {
 private final AccountRepository accounts; private final TransferRepository transfers; private final ObjectProvider<TransferDebitHook> transferDebitHook;
 public WalletService(AccountRepository accounts,TransferRepository transfers,ObjectProvider<TransferDebitHook> transferDebitHook){this.accounts=accounts;this.transfers=transfers;this.transferDebitHook=transferDebitHook;}
 @Transactional public AccountResponse createAccount(){Account a=accounts.save(new Account());return new AccountResponse(a.getId(),a.getBalance());}
 @Transactional(readOnly=true) public AccountResponse balance(long id){Account a=accounts.findById(id).orElseThrow(WalletException::notFound);return new AccountResponse(id,a.getBalance());}
 @Transactional public AccountResponse deposit(long id,long amount){if(amount<=0)throw new WalletException(HttpStatus.BAD_REQUEST,"Amount must be positive");Account a=accounts.lockAll(List.of(id)).stream().findFirst().orElseThrow(WalletException::notFound);try{a.setBalance(Math.addExact(a.getBalance(),amount));}catch(ArithmeticException e){throw WalletException.conflict("Balance limit exceeded");}return new AccountResponse(id,a.getBalance());}
 @Transactional public TransferResponse transfer(long from,long to,long amount){
  if(amount<=0)throw new WalletException(HttpStatus.BAD_REQUEST,"Amount must be positive");
  if(from==to)throw new WalletException(HttpStatus.BAD_REQUEST,"Accounts must be different");
  List<Account> locked=accounts.lockAll(List.of(Math.min(from,to),Math.max(from,to)));if(locked.size()!=2)throw WalletException.notFound();
  Account sender=locked.stream().filter(a->a.getId()==from).findFirst().orElseThrow(WalletException::notFound);Account receiver=locked.stream().filter(a->a.getId()==to).findFirst().orElseThrow(WalletException::notFound);
  if(sender.getBalance()<amount)throw WalletException.conflict("Insufficient balance");long newReceiver;try{newReceiver=Math.addExact(receiver.getBalance(),amount);}catch(ArithmeticException e){throw WalletException.conflict("Balance limit exceeded");}
  sender.setBalance(sender.getBalance()-amount);
  TransferDebitHook hook=transferDebitHook.getIfAvailable();if(hook!=null)hook.afterDebit();
  receiver.setBalance(newReceiver);
  Transfer t=transfers.save(new Transfer(from,to,amount));return response(t);
 }
 private TransferResponse response(Transfer t){return new TransferResponse(t.getId(),t.getFromAccountId(),t.getToAccountId(),t.getAmount());}
}
