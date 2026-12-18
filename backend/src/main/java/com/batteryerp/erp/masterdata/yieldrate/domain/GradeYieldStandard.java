package com.batteryerp.erp.masterdata.yieldrate.domain;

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
import java.time.LocalDate;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "grade_yield_standard")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class GradeYieldStandard extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;

    @Column(nullable = false, length = 2)
    private String grade;

    @Column(nullable = false, precision = 8, scale = 4)
    private BigDecimal ratio;

    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom;
}
