package com.example.wallet.entity;
import jakarta.persistence.*; import java.time.Instant;
@Entity @Table(name="transfers", indexes={@Index(name="idx_transfer_from",columnList="from_account_id"),@Index(name="idx_transfer_to",columnList="to_account_id")})
public class Transfer {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(name="from_account_id",nullable=false) private Long fromAccountId;
 @Column(name="to_account_id",nullable=false) private Long toAccountId;
 @Column(nullable=false) private Long amount;
 @Column(name="created_at",nullable=false,updatable=false) private Instant createdAt=Instant.now();
 protected Transfer() {}
 public Transfer(long from,long to,long amount){this.fromAccountId=from;this.toAccountId=to;this.amount=amount;}
 public Long getId(){return id;} public Long getFromAccountId(){return fromAccountId;} public Long getToAccountId(){return toAccountId;} public Long getAmount(){return amount;} public Instant getCreatedAt(){return createdAt;}
}
