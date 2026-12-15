package com.example.wallet.service;

/** Optional extension point invoked after a transfer debit, before the credit. */
@FunctionalInterface
public interface TransferDebitHook {
    void afterDebit();
}
