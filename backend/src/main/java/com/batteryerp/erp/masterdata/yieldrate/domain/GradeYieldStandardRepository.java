package com.batteryerp.erp.masterdata.yieldrate.domain;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GradeYieldStandardRepository extends JpaRepository<GradeYieldStandard, Long> {

    @EntityGraph(attributePaths = "item")
    List<GradeYieldStandard> findAllByOrderByGradeAsc();
}
