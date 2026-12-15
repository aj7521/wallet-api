package com.example.wallet.entity;
import jakarta.persistence.*; import org.hibernate.annotations.Check; import java.time.Instant;
@Entity @Table(name="accounts") @Check(constraints="balance >= 0")
public class Account {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false) private Long balance=0L;
 @Column(name="created_at",nullable=false,updatable=false) private Instant createdAt=Instant.now();
 public Account() {} public Long getId(){return id;} public Long getBalance(){return balance;} public Instant getCreatedAt(){return createdAt;} public void setBalance(long balance){this.balance=balance;}
}
