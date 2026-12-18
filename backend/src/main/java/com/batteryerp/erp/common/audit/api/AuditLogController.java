package com.batteryerp.erp.common.audit.api;

import com.batteryerp.erp.common.api.ApiResponse;
import com.batteryerp.erp.common.api.PageResponse;
import com.batteryerp.erp.common.audit.application.AuditLogQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/audit-logs")
@RequiredArgsConstructor
public class AuditLogController {

    private final AuditLogQueryService auditLogQueryService;

    @GetMapping
    public ApiResponse<PageResponse<AuditLogResponse>> list(@PageableDefault(size = 50) Pageable pageable) {
        return ApiResponse.ok(auditLogQueryService.findAll(pageable));
    }
}
