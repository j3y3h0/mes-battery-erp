package com.batteryerp.erp.sales.domain;

import com.batteryerp.erp.common.error.BusinessException;
import com.batteryerp.erp.common.error.ErrorCode;
import com.batteryerp.erp.common.jpa.BaseEntity;
import com.batteryerp.erp.masterdata.item.domain.Item;
import com.batteryerp.erp.masterdata.partner.domain.Partner;
import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Getter
@Entity
@Table(name = "sales_order")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SalesOrder extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_no", nullable = false, length = 20, unique = true)
    private String orderNo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "partner_id", nullable = false)
    private Partner customer;

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 30)
    private SalesOrderStatus status;

    @Version
    @Column(nullable = false)
    private Long version;

    @OneToMany(mappedBy = "salesOrder", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("lineNo")
    private List<SalesOrderLine> lines = new ArrayList<>();

    public static SalesOrder draft(String orderNo, Partner customer, LocalDate dueDate) {
        SalesOrder order = new SalesOrder();
        order.orderNo = orderNo;
        order.customer = customer;
        order.dueDate = dueDate;
        order.status = SalesOrderStatus.DRAFT;
        return order;
    }

    public void addLine(Item item, String grade, BigDecimal quantity) {
        lines.add(SalesOrderLine.create(this, lines.size() + 1, item, grade, quantity));
    }

    public void confirm() {
        if (status != SalesOrderStatus.DRAFT) {
            throw new BusinessException(ErrorCode.INVALID_SALES_TRANSITION);
        }
        status = SalesOrderStatus.CONFIRMED;
    }
}
