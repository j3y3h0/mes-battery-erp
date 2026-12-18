package com.batteryerp.erp.masterdata.partner.domain;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PartnerRepository extends JpaRepository<Partner, Long> {

    List<Partner> findAllByOrderByCodeAsc();

    Optional<Partner> findByCode(String code);
}
