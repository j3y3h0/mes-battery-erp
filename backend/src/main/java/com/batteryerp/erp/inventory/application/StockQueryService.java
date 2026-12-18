package com.batteryerp.erp.inventory.application;

import com.batteryerp.erp.common.api.PageResponse;
import com.batteryerp.erp.inventory.domain.Stock;
import com.batteryerp.erp.inventory.domain.StockRepository;
import com.batteryerp.erp.inventory.domain.StockTransaction;
import com.batteryerp.erp.inventory.domain.StockTransactionRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StockQueryService {

    private final StockRepository stockRepository;
    private final StockTransactionRepository stockTransactionRepository;

    public PageResponse<StockBalanceResponse> balances(Pageable pageable) {
        return PageResponse.from(stockRepository.findPage(pageable).map(StockBalanceResponse::from));
    }

    public List<GradeStockResponse> byGrade() {
        return stockRepository.summarizeByGrade().stream()
                .map(row -> new GradeStockResponse((String) row[0], (BigDecimal) row[1], (BigDecimal) row[2]))
                .toList();
    }

    public PageResponse<StockTransactionResponse> transactions(Pageable pageable) {
        return PageResponse.from(stockTransactionRepository.findPage(pageable).map(StockTransactionResponse::from));
    }

    public record StockBalanceResponse(
            Long id,
            String itemCode,
            String itemName,
            String locationCode,
            String locationName,
            String grade,
            BigDecimal quantity,
            BigDecimal allocatedQuantity,
            BigDecimal available) {
        static StockBalanceResponse from(Stock stock) {
            return new StockBalanceResponse(
                    stock.getId(),
                    stock.getItem().getCode(),
                    stock.getItem().getName(),
                    stock.getStorageLocation().getCode(),
                    stock.getStorageLocation().getName(),
                    stock.getStorageLocation().getGrade(),
                    stock.getQuantity(),
                    stock.getAllocatedQuantity(),
                    stock.available());
        }
    }

    public record GradeStockResponse(String grade, BigDecimal quantity, BigDecimal available) {}

    public record StockTransactionResponse(
            Long id,
            String itemCode,
            String locationCode,
            BigDecimal signedQuantity,
            String movementType,
            String sourceType,
            String sourceRef,
            String reason,
            LocalDate bizDate) {
        static StockTransactionResponse from(StockTransaction tx) {
            return new StockTransactionResponse(
                    tx.getId(),
                    tx.getItem().getCode(),
                    tx.getStorageLocation().getCode(),
                    tx.getSignedQuantity(),
                    tx.getMovementType(),
                    tx.getSourceType(),
                    tx.getSourceRef(),
                    tx.getReason(),
                    tx.getBizDate());
        }
    }
}
