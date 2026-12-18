package com.batteryerp.erp.sales.domain;

import com.batteryerp.erp.common.jpa.BaseEntity;
import com.batteryerp.erp.masterdata.item.domain.Item;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "sales_order_line")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SalesOrderLine extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sales_order_id", nullable = false)
    private SalesOrder salesOrder;

    @Column(name = "line_no", nullable = false)
    private int lineNo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;

    @Column(nullable = false, length = 2)
    private String grade;

    @Column(nullable = false, precision = 18, scale = 4)
    private BigDecimal quantity;

    static SalesOrderLine create(SalesOrder salesOrder, int lineNo, Item item, String grade, BigDecimal quantity) {
        SalesOrderLine line = new SalesOrderLine();
        line.salesOrder = salesOrder;
        line.lineNo = lineNo;
        line.item = item;
        line.grade = grade;
        line.quantity = quantity;
        return line;
    }
}
