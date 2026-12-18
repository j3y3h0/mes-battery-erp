package com.batteryerp.erp.inventory.api;

import com.batteryerp.erp.common.api.ApiResponse;
import com.batteryerp.erp.common.api.PageResponse;
import com.batteryerp.erp.inventory.application.StockAdjustmentService;
import com.batteryerp.erp.inventory.application.StockQueryService;
import com.batteryerp.erp.inventory.application.StockQueryService.GradeStockResponse;
import com.batteryerp.erp.inventory.application.StockQueryService.StockBalanceResponse;
import com.batteryerp.erp.inventory.application.StockQueryService.StockTransactionResponse;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class StockController {

    private final StockQueryService stockQueryService;
    private final StockAdjustmentService stockAdjustmentService;

    @GetMapping("/stocks")
    public ApiResponse<PageResponse<StockBalanceResponse>> stocks(
            @PageableDefault(size = 50, sort = "id", direction = Sort.Direction.ASC) Pageable pageable) {
        return ApiResponse.ok(stockQueryService.balances(pageable));
    }

    @GetMapping("/stocks/by-grade")
    public ApiResponse<List<GradeStockResponse>> byGrade() {
        return ApiResponse.ok(stockQueryService.byGrade());
    }

    @GetMapping("/stock-transactions")
    public ApiResponse<PageResponse<StockTransactionResponse>> transactions(
            @PageableDefault(size = 50, sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        return ApiResponse.ok(stockQueryService.transactions(pageable));
    }

    @PostMapping("/stock-adjustments")
    public ApiResponse<Void> adjust(@Valid @RequestBody StockAdjustmentRequest request) {
        stockAdjustmentService.adjust(request);
        return ApiResponse.ok(null);
    }
}
