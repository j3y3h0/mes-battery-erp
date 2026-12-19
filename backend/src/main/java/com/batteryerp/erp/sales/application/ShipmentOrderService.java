package com.batteryerp.erp.sales.application;

import com.batteryerp.erp.common.api.PageResponse;
import com.batteryerp.erp.common.document.DocumentNumberService;
import com.batteryerp.erp.common.error.BusinessException;
import com.batteryerp.erp.common.error.ErrorCode;
import com.batteryerp.erp.inventory.application.StockLedgerService;
import com.batteryerp.erp.masterdata.location.domain.LocationType;
import com.batteryerp.erp.masterdata.location.domain.StorageLocation;
import com.batteryerp.erp.masterdata.location.domain.StorageLocationRepository;
import com.batteryerp.erp.sales.api.ShipmentOrderRequest;
import com.batteryerp.erp.sales.domain.SalesOrderLine;
import com.batteryerp.erp.sales.domain.SalesOrderLineRepository;
import com.batteryerp.erp.sales.domain.SalesOrderStatus;
import com.batteryerp.erp.sales.domain.ShipmentOrder;
import com.batteryerp.erp.sales.domain.ShipmentOrderRepository;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class ShipmentOrderService {

    static final String CHANGE_COUNTER = "shipment-order-change";
    static final String CHANGE_PERIOD = "GLOBAL";
    private static final DateTimeFormatter PERIOD = DateTimeFormatter.ofPattern("yyMMdd");

    private final ShipmentOrderRepository shipmentOrderRepository;
    private final SalesOrderLineRepository salesOrderLineRepository;
    private final StorageLocationRepository storageLocationRepository;
    private final StockLedgerService stockLedgerService;
    private final DocumentNumberService documentNumberService;
    private final TransactionTemplate transactionTemplate;

    public ShipmentOrderService(
            ShipmentOrderRepository shipmentOrderRepository,
            SalesOrderLineRepository salesOrderLineRepository,
            StorageLocationRepository storageLocationRepository,
            StockLedgerService stockLedgerService,
            DocumentNumberService documentNumberService,
            PlatformTransactionManager transactionManager) {
        this.shipmentOrderRepository = shipmentOrderRepository;
        this.salesOrderLineRepository = salesOrderLineRepository;
        this.storageLocationRepository = storageLocationRepository;
        this.stockLedgerService = stockLedgerService;
        this.documentNumberService = documentNumberService;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @Transactional
    public ShipmentOrderResponse create(ShipmentOrderRequest request) {
        if (request.quantity().signum() <= 0) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "출하 수량은 0보다 커야 합니다.");
        }
        SalesOrderLine line = salesOrderLineRepository
                .findWithOrderById(request.salesOrderLineId())
                .orElseThrow(() -> new BusinessException(ErrorCode.SALES_ORDER_NOT_FOUND, "수주 라인을 찾을 수 없습니다."));
        if (line.getSalesOrder().getStatus() != SalesOrderStatus.CONFIRMED) {
            throw new BusinessException(ErrorCode.INVALID_SALES_TRANSITION, "확정된 수주만 출하지시를 만들 수 있습니다.");
        }
        if (line.getItem().isMesManaged()
                && (request.quantity().stripTrailingZeros().scale() > 0
                        || request.quantity().compareTo(BigDecimal.valueOf(Integer.MAX_VALUE)) > 0))
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        BigDecimal open = shipmentOrderRepository.sumOpenQuantity(line.getId());
        if (open.add(request.quantity()).compareTo(line.getQuantity()) > 0) {
            throw new BusinessException(ErrorCode.SALES_QUANTITY_EXCEEDED);
        }
        String period = request.shipDate().format(PERIOD);
        documentNumberService.prepare("SHIPMENT_ORDER", period);
        int seq = documentNumberService.next("SHIPMENT_ORDER", period);
        ShipmentOrder order = ShipmentOrder.draft(
                "SHP" + period + "%04d".formatted(seq),
                line,
                line.getSalesOrder().getCustomer(),
                request.quantity(),
                request.shipDate());
        return ShipmentOrderResponse.from(shipmentOrderRepository.save(order));
    }

    public ShipmentOrderResponse release(String shipmentNo) {
        documentNumberService.prepare(CHANGE_COUNTER, CHANGE_PERIOD);
        var result = new ShipmentOrderResponse[1];
        documentNumberService.withCounter(
                CHANGE_COUNTER,
                CHANGE_PERIOD,
                () -> result[0] = retry(() -> transactionTemplate.execute(status -> {
                    long changeSeq = documentNumberService.nextInCurrentTransaction(CHANGE_COUNTER, CHANGE_PERIOD);
                    ShipmentOrder order = locked(shipmentNo);
                    StorageLocation location = gradeLocation(order.getGrade());
                    stockLedgerService.allocate(order.getItem().getId(), location.getId(), order.getQuantity());
                    order.release(changeSeq);
                    return ShipmentOrderResponse.from(order);
                })));
        return result[0];
    }

    public ShipmentOrderResponse closeRemainder(String shipmentNo) {
        documentNumberService.prepare(CHANGE_COUNTER, CHANGE_PERIOD);
        var result = new ShipmentOrderResponse[1];
        documentNumberService.withCounter(
                CHANGE_COUNTER,
                CHANGE_PERIOD,
                () -> result[0] = retry(() -> transactionTemplate.execute(status -> {
                    long changeSeq = documentNumberService.nextInCurrentTransaction(CHANGE_COUNTER, CHANGE_PERIOD);
                    ShipmentOrder order = locked(shipmentNo);
                    StorageLocation location = gradeLocation(order.getGrade());
                    stockLedgerService.releaseAllocation(
                            order.getItem().getId(), location.getId(), order.openQuantity());
                    order.closeRemainder(changeSeq);
                    return ShipmentOrderResponse.from(order);
                })));
        return result[0];
    }

    private ShipmentOrderResponse retry(java.util.function.Supplier<ShipmentOrderResponse> action) {
        RuntimeException last = null;
        for (int attempt = 0; attempt < 8; attempt++) {
            try {
                return action.get();
            } catch (BusinessException e) {
                throw e;
            } catch (RuntimeException e) {
                if (!isLockWait(e)) {
                    throw e;
                }
                last = e;
            }
        }
        throw last == null ? new IllegalStateException("출하지시 반영에 실패했습니다.") : last;
    }

    private boolean isLockWait(Throwable error) {
        Throwable current = error;
        while (current != null) {
            if (current instanceof org.springframework.dao.TransientDataAccessException
                    || current instanceof org.springframework.transaction.UnexpectedRollbackException) {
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

    @Transactional(readOnly = true)
    public PageResponse<ShipmentOrderResponse> findAll(Pageable pageable) {
        return PageResponse.from(shipmentOrderRepository.findAll(pageable).map(ShipmentOrderResponse::from));
    }

    private ShipmentOrder locked(String shipmentNo) {
        return shipmentOrderRepository
                .findForUpdate(shipmentNo)
                .orElseThrow(() -> new BusinessException(ErrorCode.SHIPMENT_NOT_FOUND));
    }

    private StorageLocation gradeLocation(String grade) {
        return storageLocationRepository
                .findByLocationTypeAndGrade(LocationType.FG, grade)
                .orElseThrow(() -> new BusinessException(ErrorCode.LOCATION_NOT_FOUND, "등급 저장위치가 없습니다: " + grade));
    }
}
