package com.batteryerp.erp.masterdata.location.domain;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LocationMappingRepository extends JpaRepository<LocationMapping, Long> {

    @EntityGraph(attributePaths = "storageLocation")
    List<LocationMapping> findAllByOrderByExternalCodeAsc();
}
