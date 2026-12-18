package com.batteryerp.erp.masterdata.location.domain;

import com.batteryerp.erp.common.jpa.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Getter
@Entity
@Table(name = "storage_location")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StorageLocation extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 20, unique = true)
    private String code;

    @Column(nullable = false, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "location_type", nullable = false, length = 20)
    private LocationType locationType;

    @Column(length = 2)
    private String grade;

    @Column(nullable = false)
    private boolean active = true;

    public static StorageLocation create(String code, String name, LocationType locationType, String grade) {
        StorageLocation location = new StorageLocation();
        location.code = code;
        location.name = name;
        location.locationType = locationType;
        location.grade = grade;
        location.active = true;
        return location;
    }
}
