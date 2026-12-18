package com.batteryerp.erp.masterdata.location.domain;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StorageLocationRepository extends JpaRepository<StorageLocation, Long> {

    List<StorageLocation> findAllByOrderByCodeAsc();

    Optional<StorageLocation> findByCode(String code);

    Optional<StorageLocation> findByLocationTypeAndGrade(LocationType locationType, String grade);
}
