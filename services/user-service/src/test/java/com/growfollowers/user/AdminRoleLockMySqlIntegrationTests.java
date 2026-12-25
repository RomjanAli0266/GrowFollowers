
package com.growfollowers.user;

import com.growfollowers.user.entity.AdminRoleLock;
import com.growfollowers.user.repository.AdminRoleLockRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("mysql-test")
class AdminRoleLockMySqlIntegrationTests {

    @Autowired
    private AdminRoleLockRepository adminRoleLockRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    void pessimisticWriteLockShouldBlockAnotherTransaction() throws Exception {

        TransactionTemplate transactionTemplate =
                new TransactionTemplate(transactionManager);

        CountDownLatch firstTransactionHasLock = new CountDownLatch(1);
        CountDownLatch releaseFirstTransaction = new CountDownLatch(1);
        CountDownLatch secondTransactionAttemptingLock = new CountDownLatch(1);

        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            Future<?> firstTransaction = executor.submit(() ->
                    transactionTemplate.executeWithoutResult(status -> {

                        AdminRoleLock lock = adminRoleLockRepository
                                .findByIdForUpdate(1L)
                                .orElseThrow(() ->
                                        new AssertionError("Admin lock row 1 is missing"));

                        firstTransactionHasLock.countDown();

                        await(releaseFirstTransaction);
                    })
            );

            assertTrue(
                    firstTransactionHasLock.await(10, TimeUnit.SECONDS),
                    "First transaction did not acquire the database lock"
            );

            Future<?> secondTransaction = executor.submit(() -> {
                secondTransactionAttemptingLock.countDown();

                transactionTemplate.executeWithoutResult(status ->
                        adminRoleLockRepository.findByIdForUpdate(1L)
                                .orElseThrow(() ->
                                        new AssertionError("Admin lock row 1 is missing"))
                );
            });

            assertTrue(
                    secondTransactionAttemptingLock.await(10, TimeUnit.SECONDS),
                    "Second transaction did not start"
            );

            assertThrows(
                    TimeoutException.class,
                    () -> secondTransaction.get(500, TimeUnit.MILLISECONDS),
                    "Second transaction should wait while the first holds the lock"
            );

            releaseFirstTransaction.countDown();

            firstTransaction.get(10, TimeUnit.SECONDS);
            secondTransaction.get(10, TimeUnit.SECONDS);

            assertTrue(
                    adminRoleLockRepository.existsById(1L),
                    "Admin lock row should still exist"
            );

        } finally {
            releaseFirstTransaction.countDown();
            executor.shutdownNow();
            executor.awaitTermination(10, TimeUnit.SECONDS);
        }
    }

    private static void await(CountDownLatch latch) {
        try {
            if (!latch.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException(
                        "Timed out waiting to release the first transaction"
                );
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(
                    "Transaction was interrupted",
                    exception
            );
        }
    }
}
