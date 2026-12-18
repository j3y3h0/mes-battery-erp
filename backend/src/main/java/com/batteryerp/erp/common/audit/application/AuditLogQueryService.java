package com.batteryerp.erp.common.audit.application;

import com.batteryerp.erp.common.api.PageResponse;
import com.batteryerp.erp.common.audit.AuditRevision;
import com.batteryerp.erp.common.audit.api.AuditLogResponse;
import com.batteryerp.erp.masterdata.item.domain.Item;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.hibernate.envers.AuditReaderFactory;
import org.hibernate.envers.RevisionType;
import org.hibernate.envers.query.AuditEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuditLogQueryService {

    private final EntityManager entityManager;

    public PageResponse<AuditLogResponse> findAll(Pageable pageable) {
        var reader = AuditReaderFactory.get(entityManager);
        @SuppressWarnings("unchecked")
        List<Object[]> rows = reader.createQuery()
                .forRevisionsOfEntity(Item.class, false, true)
                .addOrder(AuditEntity.revisionNumber().desc())
                .setFirstResult((int) pageable.getOffset())
                .setMaxResults(pageable.getPageSize())
                .getResultList();
        Number total = (Number) reader.createQuery()
                .forRevisionsOfEntity(Item.class, false, true)
                .addProjection(AuditEntity.revisionNumber().count())
                .getSingleResult();
        long totalElements = total.longValue();
        int totalPages =
                pageable.getPageSize() == 0 ? 0 : (int) Math.ceil((double) totalElements / pageable.getPageSize());
        List<AuditLogResponse> content = rows.stream().map(this::toResponse).toList();
        return new PageResponse<>(content, pageable.getPageNumber(), pageable.getPageSize(), totalElements, totalPages);
    }

    private AuditLogResponse toResponse(Object[] row) {
        Item item = (Item) row[0];
        AuditRevision revision = (AuditRevision) row[1];
        RevisionType revisionType = (RevisionType) row[2];
        return new AuditLogResponse(
                revision.getId(),
                revisionType.name(),
                Instant.ofEpochMilli(revision.getRevisedAt()),
                Item.class.getSimpleName(),
                item.getId(),
                item.getUpdatedBy(),
                item.getCode() + " " + item.getName());
    }
}
