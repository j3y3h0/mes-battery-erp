package com.batteryerp.erp.integration.mes;

import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class Orders {
    private final JdbcTemplate db;

    record Release(String erpOrderNo, String itemCode, int quantity, LocalDate dueDate) {}

    record Order(String erpOrderNo, String itemCode, int quantity, LocalDate dueDate, String lineCode, String status) {}

    record Page(List<Order> orders, long nextCursor) {}

    private static final String SELECT = """
        select o.order_no,i.code,o.quantity,o.due_date,o.status,o.change_seq
        from mes_order o join item i on i.id=o.item_id
        """;

    private Order read(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new Order(
                rs.getString(1),
                rs.getString(2),
                rs.getInt(3),
                rs.getObject(4, LocalDate.class),
                "F1",
                rs.getString(5));
    }

    @GetMapping("/erp/v1/work-orders")
    Page feed(@RequestParam(defaultValue = "0") long cursor) {
        return db.query(
                SELECT + " where change_seq>? order by change_seq limit 200",
                rs -> {
                    List<Order> orders = new java.util.ArrayList<>();
                    long next = cursor;
                    while (rs.next()) {
                        orders.add(read(rs));
                        next = rs.getLong(6);
                    }
                    return new Page(orders, next);
                },
                cursor);
    }

    @GetMapping("/erp/v1/work-orders/{no}")
    ResponseEntity<Order> one(@PathVariable String no) {
        return ResponseEntity.of(db.query(SELECT + " where order_no=?", (rs, n) -> read(rs), no).stream()
                .findFirst());
    }
    // 행 잠금을 커밋까지 유지해 커서 역전을 막는다.
    private long advance() {
        db.update("update mes_counter set seq=seq+1 where id=1");
        return db.queryForObject("select seq from mes_counter where id=1", Long.class);
    }

    @Transactional
    @PostMapping("/api/production-orders")
    ResponseEntity<Order> release(@RequestBody Release r) {
        if (r.erpOrderNo == null
                || !r.erpOrderNo.matches("[A-Za-z0-9_-]{1,32}")
                || r.quantity <= 0
                || r.dueDate == null) return ResponseEntity.badRequest().build();
        long seq = advance();
        if (one(r.erpOrderNo).getStatusCode().is2xxSuccessful())
            return ResponseEntity.status(409).build();
        int count = db.update("""
            insert into mes_order(order_no,item_id,quantity,due_date,status,change_seq)
            select ?,id,?,?,'RELEASED',? from item where code=? and active and mes_managed
            """, r.erpOrderNo, r.quantity, r.dueDate, seq, r.itemCode);
        return count == 0 ? ResponseEntity.badRequest().build() : one(r.erpOrderNo);
    }

    @Transactional
    @PostMapping("/api/production-orders/{no}/cancel")
    ResponseEntity<Order> cancel(@PathVariable String no) {
        long seq = advance();
        int count = db.update(
                "update mes_order set status='CANCELLED',change_seq=? where order_no=? and status='RELEASED' and not exists(select 1 from mes_report where order_no=?)",
                seq,
                no,
                no);
        return count == 0 ? ResponseEntity.status(409).build() : one(no);
    }

    /** MES 마스터 오류 해결 후 최초 발행 내용을 새 커서로 다시 노출한다. */
    @Transactional
    @PostMapping("/api/production-orders/{no}/republish")
    ResponseEntity<Order> republish(@PathVariable String no) {
        long seq = advance();
        int count = db.update("update mes_order set change_seq=? where order_no=? and status='RELEASED'", seq, no);
        return count == 0 ? ResponseEntity.status(409).build() : one(no);
    }
}
