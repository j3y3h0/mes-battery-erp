package com.batteryerp.erp;

import com.batteryerp.erp.common.error.BusinessException;
import com.batteryerp.erp.common.error.ErrorCode;
import com.batteryerp.erp.inventory.application.StockLedgerService;
import com.batteryerp.erp.inventory.domain.StockMovement;
import com.batteryerp.erp.inventory.domain.StockRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.dao.OptimisticLockingFailureException;

final class StockRace {

    private StockRace() {}

    static Result run(StockLedgerService ledger, StockRepository stocks, long itemId, long locationId)
            throws Exception {
        ledger.post(java.util.List.of(movement(itemId, locationId, new BigDecimal("100"), "seed")));
        int threads = 200;
        Counts pessimistic = deduct(ledger, itemId, locationId, threads, false);
        var balance =
                stocks.findByItemIdAndStorageLocationId(itemId, locationId).orElseThrow();
        if (pessimistic.success != 100 || pessimistic.rejected != 100 || pessimistic.other != 0) {
            throw new AssertionError("비관적 잠금 결과 " + pessimistic + " 수량 " + balance.getQuantity());
        }
        if (balance.getQuantity().compareTo(BigDecimal.ZERO) != 0) {
            throw new AssertionError("비관적 잠금 후 수량이 0이 아닙니다: " + balance.getQuantity());
        }

        ledger.post(java.util.List.of(movement(itemId, locationId, new BigDecimal("100"), "reset")));
        Counts optimistic = deduct(ledger, itemId, locationId, threads, true);
        balance = stocks.findByItemIdAndStorageLocationId(itemId, locationId).orElseThrow();
        BigDecimal expected = new BigDecimal(100 - optimistic.success);
        if (optimistic.success >= 100
                || optimistic.other != 0
                || balance.getQuantity().compareTo(expected) != 0) {
            throw new AssertionError("낙관적 잠금 결과 " + optimistic + " 수량 " + balance.getQuantity());
        }
        return new Result(pessimistic.success, optimistic.success, optimistic.conflict, balance.getQuantity());
    }

    private static Counts deduct(
            StockLedgerService ledger, long itemId, long locationId, int threads, boolean optimistic) throws Exception {
        var pool = Executors.newFixedThreadPool(threads);
        var start = new CountDownLatch(1);
        var done = new CountDownLatch(threads);
        var success = new AtomicInteger();
        var rejected = new AtomicInteger();
        var conflict = new AtomicInteger();
        var other = new AtomicInteger();
        for (int i = 0; i < threads; i++) {
            int worker = i;
            pool.submit(() -> {
                try {
                    start.await();
                    StockMovement movement =
                            movement(itemId, locationId, new BigDecimal("-1"), (optimistic ? "opt-" : "pes-") + worker);
                    if (optimistic) {
                        ledger.postOptimistic(movement);
                    } else {
                        ledger.post(java.util.List.of(movement));
                    }
                    success.incrementAndGet();
                } catch (BusinessException e) {
                    if (e.errorCode() == ErrorCode.NEGATIVE_STOCK) {
                        rejected.incrementAndGet();
                    } else {
                        other.incrementAndGet();
                    }
                } catch (OptimisticLockingFailureException e) {
                    conflict.incrementAndGet();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    other.incrementAndGet();
                } catch (RuntimeException e) {
                    other.incrementAndGet();
                } finally {
                    done.countDown();
                }
            });
        }
        start.countDown();
        done.await();
        pool.shutdown();
        return new Counts(success.get(), rejected.get(), conflict.get(), other.get());
    }

    private static StockMovement movement(long itemId, long locationId, BigDecimal quantity, String ref) {
        return new StockMovement(
                itemId, locationId, quantity, "ADJUST", "MANUAL", ref, "동시성", LocalDate.of(2026, 12, 18));
    }

    record Counts(int success, int rejected, int conflict, int other) {}

    record Result(
            int pessimisticSuccess, int optimisticSuccess, int optimisticConflict, BigDecimal optimisticQuantity) {}
}
