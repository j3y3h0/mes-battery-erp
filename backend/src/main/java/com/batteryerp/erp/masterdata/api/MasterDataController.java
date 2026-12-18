package com.batteryerp.erp.masterdata.api;

import com.batteryerp.erp.common.api.ApiResponse;
import com.batteryerp.erp.masterdata.location.domain.LocationMappingRepository;
import com.batteryerp.erp.masterdata.location.domain.StorageLocationRepository;
import com.batteryerp.erp.masterdata.partner.domain.PartnerRepository;
import com.batteryerp.erp.masterdata.yieldrate.domain.GradeYieldStandardRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class MasterDataController {

    private final StorageLocationRepository storageLocationRepository;
    private final LocationMappingRepository locationMappingRepository;
    private final GradeYieldStandardRepository gradeYieldStandardRepository;
    private final PartnerRepository partnerRepository;

    @GetMapping("/storage-locations")
    public ApiResponse<List<StorageLocationResponse>> locations() {
        var data = storageLocationRepository.findAllByOrderByCodeAsc().stream()
                .map(location -> new StorageLocationResponse(
                        location.getCode(),
                        location.getName(),
                        location.getLocationType().name(),
                        location.getGrade(),
                        location.isActive()))
                .toList();
        return ApiResponse.ok(data);
    }

    @GetMapping("/location-mappings")
    public ApiResponse<List<LocationMappingResponse>> mappings() {
        var data = locationMappingRepository.findAllByOrderByExternalCodeAsc().stream()
                .map(mapping -> new LocationMappingResponse(
                        mapping.getExternalCode(),
                        mapping.getStorageLocation() == null
                                ? null
                                : mapping.getStorageLocation().getCode(),
                        mapping.isExternal()))
                .toList();
        return ApiResponse.ok(data);
    }

    @GetMapping("/grade-yields")
    public ApiResponse<List<GradeYieldResponse>> yields() {
        var data = gradeYieldStandardRepository.findAllByOrderByGradeAsc().stream()
                .map(yield -> new GradeYieldResponse(
                        yield.getItem().getCode(), yield.getGrade(), yield.getRatio(), yield.getEffectiveFrom()))
                .toList();
        return ApiResponse.ok(data);
    }

    @GetMapping("/partners")
    public ApiResponse<List<PartnerResponse>> partners() {
        var data = partnerRepository.findAllByOrderByCodeAsc().stream()
                .map(partner -> new PartnerResponse(
                        partner.getCode(),
                        partner.getName(),
                        partner.getPartnerType().name(),
                        partner.isActive()))
                .toList();
        return ApiResponse.ok(data);
    }

    public record StorageLocationResponse(
            String code, String name, String locationType, String grade, boolean active) {}

    public record LocationMappingResponse(String externalCode, String erpCode, boolean external) {}

    public record GradeYieldResponse(String itemCode, String grade, BigDecimal ratio, LocalDate effectiveFrom) {}

    public record PartnerResponse(String code, String name, String partnerType, boolean active) {}
}
