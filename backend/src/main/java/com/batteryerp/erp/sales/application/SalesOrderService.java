package com.batteryerp.erp.sales.application;

import com.batteryerp.erp.common.api.PageResponse;
import com.batteryerp.erp.common.document.DocumentNumberService;
import com.batteryerp.erp.common.error.BusinessException;
import com.batteryerp.erp.common.error.ErrorCode;
import com.batteryerp.erp.masterdata.item.domain.Item;
import com.batteryerp.erp.masterdata.item.domain.ItemRepository;
import com.batteryerp.erp.masterdata.partner.domain.Partner;
import com.batteryerp.erp.masterdata.partner.domain.PartnerRepository;
import com.batteryerp.erp.masterdata.partner.domain.PartnerType;
import com.batteryerp.erp.sales.api.SalesOrderRequest;
import com.batteryerp.erp.sales.domain.SalesOrder;
import com.batteryerp.erp.sales.domain.SalesOrderRepository;
import java.time.format.DateTimeFormatter;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SalesOrderService {

    private static final DateTimeFormatter PERIOD = DateTimeFormatter.ofPattern("yyMMdd");
    private static final Set<String> GRADES = Set.of("A", "B", "C");

    private final SalesOrderRepository salesOrderRepository;
    private final PartnerRepository partnerRepository;
    private final ItemRepository itemRepository;
    private final DocumentNumberService documentNumberService;

    @Transactional
    public SalesOrderResponse create(SalesOrderRequest request) {
        if (request.lines().isEmpty()) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "수주 라인이 없습니다.");
        }
        Partner customer = customer(request.partnerCode());
        String period = request.dueDate().format(PERIOD);
        documentNumberService.prepare("SALES_ORDER", period);
        int seq = documentNumberService.next("SALES_ORDER", period);
        SalesOrder order = SalesOrder.draft("SO" + period + "%04d".formatted(seq), customer, request.dueDate());
        for (SalesOrderRequest.Line line : request.lines()) {
            if (!GRADES.contains(line.grade()) || line.quantity().signum() <= 0) {
                throw new BusinessException(ErrorCode.INVALID_INPUT, "등급은 A/B/C이고 수량은 0보다 커야 합니다.");
            }
            Item item = itemRepository
                    .findByCode(line.itemCode())
                    .orElseThrow(
                            () -> new BusinessException(ErrorCode.ITEM_NOT_FOUND, "품목을 찾을 수 없습니다: " + line.itemCode()));
            order.addLine(item, line.grade(), line.quantity());
        }
        return SalesOrderResponse.from(salesOrderRepository.save(order));
    }

    @Transactional
    public SalesOrderResponse confirm(String orderNo) {
        SalesOrder order = salesOrderRepository
                .findByOrderNo(orderNo)
                .orElseThrow(() -> new BusinessException(ErrorCode.SALES_ORDER_NOT_FOUND));
        order.confirm();
        return SalesOrderResponse.from(order);
    }

    @Transactional(readOnly = true)
    public PageResponse<SalesOrderResponse> findAll(Pageable pageable) {
        return PageResponse.from(salesOrderRepository.findAll(pageable).map(SalesOrderResponse::from));
    }

    private Partner customer(String code) {
        Partner partner = partnerRepository
                .findByCode(code)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "거래처를 찾을 수 없습니다: " + code));
        if (partner.getPartnerType() != PartnerType.CUSTOMER) {
            throw new BusinessException(ErrorCode.NOT_A_CUSTOMER);
        }
        return partner;
    }
}
