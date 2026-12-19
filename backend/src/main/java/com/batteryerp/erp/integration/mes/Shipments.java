package com.batteryerp.erp.integration.mes;

import com.batteryerp.erp.inventory.application.StockLedgerService;
import com.batteryerp.erp.sales.domain.ShipmentOrderRepository;
import com.batteryerp.erp.sales.domain.ShipmentStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/erp/v1/shipment-orders")
public class Shipments {
    private final JdbcTemplate db;
    private final com.batteryerp.erp.common.document.DocumentNumberService numbers;
    private final ShipmentOrderRepository orders;
    private final StockLedgerService ledger;

    record Shipment(
            String shipmentNo,
            String itemCode,
            String grade,
            int quantity,
            String shipToCode,
            LocalDate shipDate,
            String status,
            int shippedQuantity) {}

    record Page(List<Shipment> orders, long nextCursor) {}

    private static final String SELECT = """
      select s.shipment_no,i.code,s.grade,s.quantity,p.code,s.ship_date,s.status,s.shipped_quantity,s.change_seq
      from shipment_order s join item i on s.item_id=i.id join partner p on p.id=s.partner_id
      where s.change_seq is not null and i.mes_managed
      """;

    private Shipment read(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new Shipment(
                rs.getString(1),
                rs.getString(2),
                rs.getString(3),
                rs.getBigDecimal(4).intValueExact(),
                rs.getString(5),
                rs.getObject(6, LocalDate.class),
                switch (rs.getString(7)) {
                    case "CLOSED" -> "CANCELLED";
                    case "SHIPPED" -> "SHIPPED";
                    default -> "RELEASED";
                },
                rs.getBigDecimal(8).intValueExact());
    }

    @GetMapping
    Page page(@RequestParam(defaultValue = "0") long cursor) {
        return db.query(
                SELECT + " and s.change_seq>? order by s.change_seq limit 200",
                rs -> {
                    var list = new java.util.ArrayList<Shipment>();
                    long next = cursor;
                    while (rs.next()) {
                        list.add(read(rs));
                        next = rs.getLong(9);
                    }
                    return new Page(list, next);
                },
                cursor);
    }

    @GetMapping("/{no}")
    ResponseEntity<Shipment> one(@PathVariable String no) {
        return ResponseEntity.of(db.query(SELECT + " and s.shipment_no=?", (rs, n) -> read(rs), no).stream()
                .findFirst());
    }

    void ship(Inbox.Movement m, long item, long location) {
        long seq = numbers.nextInCurrentTransaction("shipment-order-change", "GLOBAL");
        var order = orders.findForUpdate(m.erpOrderNo()).orElseThrow(() -> new Inbox.Rejection("UNKNOWN_SHIPMENT"));
        Inbox.require(order.getStatus() != ShipmentStatus.CLOSED, "SHIPMENT_CANCELLED");
        Inbox.require(order.getStatus() != ShipmentStatus.DRAFT, "UNKNOWN_SHIPMENT");
        Inbox.require(order.getItem().getId() == item, "ITEM_MISMATCH");
        Inbox.require(("FG-" + order.getGrade()).equals(m.fromLocation()), "GRADE_MISMATCH");
        var qty = BigDecimal.valueOf(m.quantity());
        Inbox.require(order.openQuantity().compareTo(qty) >= 0, "SHIP_EXCEEDS");
        order.ship(qty, seq);
        ledger.releaseAllocation(item, location, qty);
    }
}
