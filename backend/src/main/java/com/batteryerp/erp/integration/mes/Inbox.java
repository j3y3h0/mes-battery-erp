package com.batteryerp.erp.integration.mes;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.function.Supplier;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.*;
import tools.jackson.databind.ObjectMapper;

@RestController
@RequestMapping("/erp/v1")
@RequiredArgsConstructor
public class Inbox {
    private final JdbcTemplate db;
    private final ObjectMapper json;
    private final TransactionTemplate tx;

    record Report(
            String messageId,
            String erpOrderNo,
            String workOrderNo,
            String itemCode,
            Integer goodQty,
            Integer defectQty,
            Map<String, Integer> goodByGrade,
            OffsetDateTime reportedAt) {}

    record Ack(String messageId, String status, String errorCode, String errorMessage) {}

    static class Rejection extends RuntimeException {
        Rejection(String code) {
            super(code);
        }
    }

    static void require(boolean valid, String code) {
        if (!valid) throw new Rejection(code);
    }

    private ResponseEntity<Ack> receive(String id, String kind, Object payload, Supplier<String> apply) {
        try {
            require(id != null && !id.isBlank() && id.length() <= 100, "INVALID_ID");
            String result = tx.execute(state -> {
                // 소규모 공장 기준으로 수신과 취소를 직렬화한다.
                db.queryForObject("select seq from mes_counter where id=1 for update", Long.class);
                var prior = db.queryForList("select kind,payload,result from mes_processed where message_id=?", id);
                if (!prior.isEmpty()) {
                    var row = prior.getFirst();
                    require(
                            kind.equals(row.get("kind"))
                                    && json.readTree((String) row.get("payload"))
                                            .equals(json.valueToTree(payload)),
                            "ID_CONFLICT");
                    return "STALE".equals(row.get("result")) ? "STALE" : "DUPLICATE";
                }
                db.update(
                        "insert into mes_processed values(?,?,?,?)",
                        id,
                        kind,
                        json.writeValueAsString(payload),
                        "ACCEPTED");
                String status = apply.get();
                if (!status.equals("ACCEPTED"))
                    db.update("update mes_processed set result=? where message_id=?", status, id);
                return status;
            });
            return ResponseEntity.ok(new Ack(id, result, null, null));
        } catch (Rejection error) {
            return ResponseEntity.status(422).body(new Ack(id, "REJECTED", error.getMessage(), error.getMessage()));
        }
    }

    @PostMapping("/production-reports")
    ResponseEntity<Ack> report(@RequestBody Report r) {
        return receive(r.messageId, "PRD", r, () -> {
            var orders = db.queryForList(
                    "select o.status,o.quantity,i.code from mes_order o join item i on i.id=o.item_id where order_no=?",
                    r.erpOrderNo);
            require(!orders.isEmpty(), "UNKNOWN_ORDER");
            var order = orders.getFirst();
            require("RELEASED".equals(order.get("status")), "ORDER_CANCELLED");
            require(order.get("code").equals(r.itemCode), "UNKNOWN_ITEM");
            require(r.reportedAt != null && r.workOrderNo != null && !r.workOrderNo.isBlank(), "INVALID_REPORT");
            require(r.goodQty != null && r.defectQty != null && r.goodQty >= 0 && r.defectQty >= 0, "INVALID_QTY");
            require((long) r.goodQty + r.defectQty <= 2L * (Integer) order.get("quantity"), "QTY_EXCEEDS");
            if (r.goodByGrade != null && !r.goodByGrade.isEmpty()) {
                require(
                        r.goodByGrade.entrySet().stream()
                                        .allMatch(e ->
                                                java.util.Set.of("A", "B", "C").contains(e.getKey())
                                                        && e.getValue() != null
                                                        && e.getValue() >= 0)
                                && r.goodByGrade.values().stream()
                                                .mapToLong(Integer::longValue)
                                                .sum()
                                        == r.goodQty,
                        "INVALID_QTY");
            }
            var previous = db.queryForList(
                    "select reported_at from mes_report where order_no=?", OffsetDateTime.class, r.erpOrderNo);
            if (!previous.isEmpty() && !r.reportedAt.isAfter(previous.getFirst())) return "STALE";
            db.update("delete from mes_report where order_no=?", r.erpOrderNo);
            db.update("insert into mes_report values(?,?,?)", r.erpOrderNo, r.messageId, r.reportedAt);
            return "ACCEPTED";
        });
    }

    @GetMapping("/production-reports/{no}")
    ResponseEntity<Report> latest(@PathVariable String no) {
        return ResponseEntity.of(db
                .queryForList(
                        "select payload from mes_report join mes_processed using(message_id) where order_no=?",
                        String.class,
                        no)
                .stream()
                .findFirst()
                .map(s -> json.readValue(s, Report.class)));
    }
}
