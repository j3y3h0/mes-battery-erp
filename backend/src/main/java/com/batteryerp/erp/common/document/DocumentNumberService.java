package com.batteryerp.erp.common.document;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
public class DocumentNumberService {

    private final DocumentSequenceRepository documentSequenceRepository;
    private final TransactionTemplate transactionTemplate;

    public int next(String docType, String period) {
        RuntimeException last = null;
        for (int attempt = 0; attempt < 8; attempt++) {
            try {
                return inTransaction(docType, period);
            } catch (RuntimeException e) {
                if (!isRetryable(e)) {
                    throw e;
                }
                last = e;
            }
        }
        throw last == null ? new IllegalStateException("채번에 실패했습니다.") : last;
    }

    private boolean isRetryable(Throwable error) {
        Throwable current = error;
        while (current != null) {
            if (current instanceof DataIntegrityViolationException
                    || current instanceof org.springframework.dao.TransientDataAccessException
                    || current instanceof java.sql.SQLIntegrityConstraintViolationException
                    || current instanceof java.sql.SQLTransientException) {
                return true;
            }
            String message = current.getMessage();
            if (message != null
                    && (message.contains("23505")
                            || message.contains("Unique")
                            || message.contains("lock")
                            || message.contains("Lock")
                            || message.contains("timeout")
                            || message.contains("Timeout"))) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    private int inTransaction(String docType, String period) {
        Integer value = transactionTemplate.execute(status -> increase(docType, period));
        return value == null ? 0 : value;
    }

    private int increase(String docType, String period) {
        DocumentSequence sequence = documentSequenceRepository
                .findForUpdate(docType, period)
                .orElseGet(() -> documentSequenceRepository.saveAndFlush(new DocumentSequence(docType, period)));
        return sequence.next();
    }
}
