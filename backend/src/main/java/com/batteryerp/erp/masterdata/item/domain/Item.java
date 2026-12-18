package com.batteryerp.erp.masterdata.item.domain;

import com.batteryerp.erp.common.jpa.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.envers.AuditTable;
import org.hibernate.envers.Audited;
import org.hibernate.type.SqlTypes;

@Getter
@Entity
@Audited
@AuditTable("item_aud")
@Table(name = "item")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Item extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 30, unique = true)
    private String code;

    @Column(nullable = false, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "item_type", nullable = false, length = 20)
    private ItemType itemType;

    @Column(nullable = false, length = 10)
    private String unit;

    @Column(name = "safety_stock", nullable = false, precision = 18, scale = 4)
    private BigDecimal safetyStock;

    @Column(name = "lot_managed", nullable = false)
    private boolean lotManaged;

    @Column(name = "mes_managed", nullable = false)
    private boolean mesManaged;

    @Column(nullable = false)
    private boolean active;

    public static Item create(
            String code,
            String name,
            ItemType itemType,
            String unit,
            BigDecimal safetyStock,
            boolean lotManaged,
            boolean mesManaged) {
        Item item = new Item();
        item.code = code;
        item.name = name;
        item.itemType = itemType;
        item.unit = unit;
        item.safetyStock = safetyStock;
        item.lotManaged = lotManaged;
        item.mesManaged = mesManaged;
        item.active = true;
        return item;
    }

    public void change(
            String name,
            ItemType itemType,
            String unit,
            BigDecimal safetyStock,
            boolean lotManaged,
            boolean mesManaged) {
        this.name = name;
        this.itemType = itemType;
        this.unit = unit;
        this.safetyStock = safetyStock;
        this.lotManaged = lotManaged;
        this.mesManaged = mesManaged;
    }

    public void changeName(String name) {
        this.name = name;
    }

    public void deactivate() {
        this.active = false;
    }
}
