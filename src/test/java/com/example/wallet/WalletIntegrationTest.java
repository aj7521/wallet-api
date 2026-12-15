package com.example.wallet;

import com.example.wallet.exception.WalletException;
import com.example.wallet.repository.TransferRepository;
import com.example.wallet.service.WalletService;
import com.example.wallet.service.TransferDebitHook;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:wallettest;DB_CLOSE_DELAY=-1")
@Import(WalletIntegrationTest.FailureHookConfiguration.class)
class WalletIntegrationTest {
    @Autowired WalletService wallet;
    @Autowired TransferRepository transfers;
    @Autowired FailureHook failureHook;

    @TestConfiguration
    static class FailureHookConfiguration {
        @Bean FailureHook failureHook() { return new FailureHook(); }
    }

    static class FailureHook implements TransferDebitHook {
        private final AtomicBoolean failNext = new AtomicBoolean();
        void failNextTransfer() { failNext.set(true); }
        @Override public void afterDebit() {
            if (failNext.compareAndSet(true, false)) {
                throw new IllegalStateException("Injected failure after sender debit");
            }
        }
    }

    @Test void successfulTransferUpdatesBothBalances() {
        var sender = wallet.createAccount();
        var receiver = wallet.createAccount();
        wallet.deposit(sender.accountId(), 5_000);

        wallet.transfer(sender.accountId(), receiver.accountId(), 2_000);

        assertEquals(3_000L, wallet.balance(sender.accountId()).balance());
        assertEquals(2_000L, wallet.balance(receiver.accountId()).balance());
    }

    @Test void insufficientBalanceLeavesBothBalancesUnchanged() {
        var sender = wallet.createAccount();
        var receiver = wallet.createAccount();
        wallet.deposit(sender.accountId(), 1_000);

        assertThrows(WalletException.class,
                () -> wallet.transfer(sender.accountId(), receiver.accountId(), 2_000));

        assertEquals(1_000L, wallet.balance(sender.accountId()).balance());
        assertEquals(0L, wallet.balance(receiver.accountId()).balance());
    }

    @Test void unexpectedFailureAfterDebitRollsBackTransfer() {
        var sender = wallet.createAccount();
        var receiver = wallet.createAccount();
        wallet.deposit(sender.accountId(), 10_000);
        wallet.deposit(receiver.accountId(), 5_000);
        long existingTransfers = transfers.count();
        failureHook.failNextTransfer();

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> wallet.transfer(sender.accountId(), receiver.accountId(), 3_000));
        assertEquals("Injected failure after sender debit", error.getMessage());

        assertEquals(10_000L, wallet.balance(sender.accountId()).balance());
        assertEquals(5_000L, wallet.balance(receiver.accountId()).balance());
        assertEquals(existingTransfers, transfers.count());
    }

    @Test void zeroAndNegativeAmountsAreRejected() {
        var sender = wallet.createAccount();
        var receiver = wallet.createAccount();
        assertThrows(WalletException.class, () -> wallet.deposit(sender.accountId(), 0));
        assertThrows(WalletException.class, () -> wallet.deposit(sender.accountId(), -1));
        assertThrows(WalletException.class, () -> wallet.transfer(sender.accountId(), receiver.accountId(), 0));
        assertThrows(WalletException.class, () -> wallet.transfer(sender.accountId(), receiver.accountId(), -1));
        assertEquals(0L, wallet.balance(sender.accountId()).balance());
        assertEquals(0L, wallet.balance(receiver.accountId()).balance());
    }

    @Test void concurrentTransfersCannotOverspendAccount() throws Exception {
        var sender = wallet.createAccount();
        var receiver = wallet.createAccount();
        wallet.deposit(sender.accountId(), 10_000);

        long initialTotal = wallet.balance(sender.accountId()).balance()
                + wallet.balance(receiver.accountId()).balance();
        ExecutorService executor = Executors.newFixedThreadPool(10);
        CountDownLatch ready = new CountDownLatch(10);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successes = new AtomicInteger();
        AtomicInteger insufficientFunds = new AtomicInteger();
        List<Future<?>> tasks = new ArrayList<>();

        try {
            for (int i = 0; i < 10; i++) {
                tasks.add(executor.submit(() -> {
                    ready.countDown();
                    if (!start.await(10, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("Timed out waiting to start transfer");
                    }
                    try {
                        wallet.transfer(sender.accountId(), receiver.accountId(), 2_000);
                        successes.incrementAndGet();
                    } catch (WalletException e) {
                        if (!"Insufficient balance".equals(e.getMessage())) {
                            throw e;
                        }
                        insufficientFunds.incrementAndGet();
                    }
                    return null;
                }));
            }

            assertTrue(ready.await(10, TimeUnit.SECONDS), "Workers did not become ready");
            start.countDown();
            for (Future<?> task : tasks) {
                try {
                    task.get(30, TimeUnit.SECONDS);
                } catch (ExecutionException e) {
                    throw new AssertionError("Concurrent transfer worker failed", e.getCause());
                }
            }
        } finally {
            start.countDown();
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(10, TimeUnit.SECONDS), "Workers did not terminate");
        }

        assertEquals(5, successes.get());
        assertEquals(5, insufficientFunds.get());
        long senderBalance = wallet.balance(sender.accountId()).balance();
        long receiverBalance = wallet.balance(receiver.accountId()).balance();
        assertEquals(0L, senderBalance);
        assertEquals(10_000L, receiverBalance);
        assertEquals(initialTotal, senderBalance + receiverBalance);
    }
}
