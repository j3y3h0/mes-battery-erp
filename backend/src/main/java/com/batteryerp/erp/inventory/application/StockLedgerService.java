package com.batteryerp.erp.inventory.application;

import com.batteryerp.erp.common.error.BusinessException;
import com.batteryerp.erp.common.error.ErrorCode;
import com.batteryerp.erp.inventory.domain.Stock;
import com.batteryerp.erp.inventory.domain.StockMovement;
import com.batteryerp.erp.inventory.domain.StockRepository;
import com.batteryerp.erp.inventory.domain.StockTransaction;
import com.batteryerp.erp.inventory.domain.StockTransactionRepository;
import com.batteryerp.erp.masterdata.item.domain.ItemRepository;
import com.batteryerp.erp.masterdata.location.domain.StorageLocationRepository;
import java.util.Comparator;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.TransientDataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class StockLedgerService {

    private final StockRepository stockRepository;
    private final StockTransactionRepository stockTransactionRepository;
    private final ItemRepository itemRepository;
    private final StorageLocationRepository storageLocationRepository;
    private final TransactionTemplate transactionTemplate;

    public StockLedgerService(
            StockRepository stockRepository,
            StockTransactionRepository stockTransactionRepository,
            ItemRepository itemRepository,
            StorageLocationRepository storageLocationRepository,
            PlatformTransactionManager transactionManager) {
        this.stockRepository = stockRepository;
        this.stockTransactionRepository = stockTransactionRepository;
        this.itemRepository = itemRepository;
        this.storageLocationRepository = storageLocationRepository;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.transactionTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public void post(List<StockMovement> movements) {
        if (movements.isEmpty()) {
            return;
        }
        List<StockMovement> sorted = movements.stream()
                .sorted(Comparator.comparingLong(StockMovement::itemId).thenComparingLong(StockMovement::locationId))
                .toList();
        sorted.forEach(movement -> ensureRow(movement.itemId(), movement.locationId()));
        RuntimeException last = null;
        for (int attempt = 0; attempt < 8; attempt++) {
            try {
                transactionTemplate.executeWithoutResult(status -> apply(sorted));
                return;
            } catch (BusinessException e) {
                throw e;
            } catch (RuntimeException e) {
                if (!isRetryable(e)) {
                    throw e;
                }
                last = e;
            }
        }
        throw last == null ? new IllegalStateException("재고 반영에 실패했습니다.") : last;
    }

    public void allocate(long itemId, long locationId, java.math.BigDecimal quantity) {
        Stock stock = stockRepository
                .findForUpdate(itemId, locationId)
                .orElseThrow(() -> new BusinessException(ErrorCode.INSUFFICIENT_AVAILABLE));
        stock.allocate(quantity);
    }

    public void releaseAllocation(long itemId, long locationId, java.math.BigDecimal quantity) {
        Stock stock = stockRepository
                .findForUpdate(itemId, locationId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "재고 행이 없습니다."));
        stock.releaseAllocation(quantity);
    }

    /** 버전만 보고 반영한다. 충돌하면 재시도하지 않는다. 잠금 방식 비교용이다. */
    @Transactional
    public void postOptimistic(StockMovement movement) {
        Stock stock = stockRepository
                .findByItemIdAndStorageLocationId(movement.itemId(), movement.locationId())
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "재고 행이 없습니다."));
        stock.apply(movement.signedQuantity());
        stockTransactionRepository.save(StockTransaction.record(stock, movement));
        stockRepository.flush();
    }

    private void ensureRow(long itemId, long locationId) {
        if (stockRepository.findByItemIdAndStorageLocationId(itemId, locationId).isPresent()) {
            return;
        }
        try {
            transactionTemplate.executeWithoutResult(status -> stockRepository.saveAndFlush(Stock.zero(
                    itemRepository.getReferenceById(itemId), storageLocationRepository.getReferenceById(locationId))));
        } catch (DataIntegrityViolationException ignored) {
            // 다른 트랜잭션이 같은 키를 먼저 넣었다.
        }
    }

    /** 멱등 키와 재고 원장을 동일 트랜잭션으로 커밋한다. */
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public void postInTransaction(List<StockMovement> movements) {
        var sorted = movements.stream()
                .sorted(Comparator.comparingLong(StockMovement::itemId).thenComparingLong(StockMovement::locationId))
                .toList();
        sorted.forEach(m -> ensureRow(m.itemId(), m.locationId()));
        apply(sorted);
    }

    private void apply(List<StockMovement> movements) {
        for (StockMovement movement : movements) {
            Stock stock = stockRepository
                    .findForUpdate(movement.itemId(), movement.locationId())
                    .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "재고 행이 없습니다."));
            stock.apply(movement.signedQuantity());
            stockTransactionRepository.save(StockTransaction.record(stock, movement));
        }
    }

    private boolean isRetryable(Throwable error) {
        Throwable current = error;
        while (current != null) {
            if (current instanceof TransientDataAccessException || current instanceof java.sql.SQLTransientException) {
                return true;
            }
            String message = current.getMessage();
            if (message != null
                    && (message.contains("lock") || message.contains("Lock") || message.contains("timeout"))) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}
