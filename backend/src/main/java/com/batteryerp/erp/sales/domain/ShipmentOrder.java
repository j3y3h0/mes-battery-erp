package com.batteryerp.erp.sales.domain;

import com.batteryerp.erp.common.error.BusinessException;
import com.batteryerp.erp.common.error.ErrorCode;
import com.batteryerp.erp.common.jpa.BaseEntity;
import com.batteryerp.erp.masterdata.item.domain.Item;
import com.batteryerp.erp.masterdata.partner.domain.Partner;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Getter
@Entity
@Table(name = "shipment_order")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ShipmentOrder extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "shipment_no", nullable = false, length = 20, unique = true)
    private String shipmentNo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sales_order_line_id", nullable = false)
    private SalesOrderLine salesOrderLine;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;

    @Column(nullable = false, length = 2)
    private String grade;

    @Column(nullable = false, precision = 18, scale = 4)
    private BigDecimal quantity;

    @Column(name = "shipped_quantity", nullable = false, precision = 18, scale = 4)
    private BigDecimal shippedQuantity;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "partner_id", nullable = false)
    private Partner customer;

    @Column(name = "ship_date", nullable = false)
    private LocalDate shipDate;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 30)
    private ShipmentStatus status;

    @Column(name = "change_seq", unique = true)
    private Long changeSeq;

    @Version
    @Column(nullable = false)
    private Long version;

    public static ShipmentOrder draft(
            String shipmentNo, SalesOrderLine line, Partner customer, BigDecimal quantity, LocalDate shipDate) {
        ShipmentOrder order = new ShipmentOrder();
        order.shipmentNo = shipmentNo;
        order.salesOrderLine = line;
        order.item = line.getItem();
        order.grade = line.getGrade();
        order.quantity = quantity;
        order.shippedQuantity = BigDecimal.ZERO;
        order.customer = customer;
        order.shipDate = shipDate;
        order.status = ShipmentStatus.DRAFT;
        return order;
    }

    public void release(long changeSeq) {
        if (status != ShipmentStatus.DRAFT) {
            throw new BusinessException(ErrorCode.INVALID_SHIPMENT_TRANSITION);
        }
        status = ShipmentStatus.RELEASED;
        this.changeSeq = changeSeq;
    }

    public BigDecimal openQuantity() {
        return quantity.subtract(shippedQuantity);
    }

    public void ship(BigDecimal amount, long seq) {
        if ((status != ShipmentStatus.RELEASED && status != ShipmentStatus.PARTIALLY_SHIPPED)
                || amount.signum() <= 0
                || amount.compareTo(openQuantity()) > 0)
            throw new BusinessException(ErrorCode.INVALID_SHIPMENT_TRANSITION);
        shippedQuantity = shippedQuantity.add(amount);
        status = openQuantity().signum() == 0 ? ShipmentStatus.SHIPPED : ShipmentStatus.PARTIALLY_SHIPPED;
        changeSeq = seq;
    }

    public void closeRemainder(long changeSeq) {
        if (status != ShipmentStatus.RELEASED && status != ShipmentStatus.PARTIALLY_SHIPPED) {
            throw new BusinessException(ErrorCode.INVALID_SHIPMENT_TRANSITION);
        }
        status = ShipmentStatus.CLOSED;
        this.changeSeq = changeSeq;
    }
}
