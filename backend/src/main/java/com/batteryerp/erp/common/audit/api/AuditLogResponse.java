package com.batteryerp.erp.common.audit.api;

import java.time.Instant;

public record AuditLogResponse(
        long revision,
        String revisionType,
        Instant revisedAt,
        String entityName,
        Long entityId,
        String changedBy,
        String summary) {}
