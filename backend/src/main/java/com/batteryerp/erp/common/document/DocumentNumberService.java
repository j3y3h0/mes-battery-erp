package com.batteryerp.erp.common.document;

import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
public class DocumentNumberService {

    private final DocumentSequenceRepository documentSequenceRepository;
    private final TransactionTemplate transactionTemplate;
    private final java.util.concurrent.ConcurrentHashMap<String, Object> guards =
            new java.util.concurrent.ConcurrentHashMap<>();

    /** 채번 행이 없으면 업무 트랜잭션 밖에서 만들어, 이후 증분은 그 트랜잭션과 함께 커밋된다. */
    public void prepare(String docType, String period) {
        TransactionTemplate isolated = new TransactionTemplate(transactionTemplate.getTransactionManager());
        isolated.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        try {
            isolated.executeWithoutResult(status -> {
                if (documentSequenceRepository
                        .findById(new DocumentSequence.Key(docType, period))
                        .isEmpty()) {
                    documentSequenceRepository.saveAndFlush(new DocumentSequence(docType, period));
                }
            });
        } catch (DataIntegrityViolationException ignored) {
            // 다른 트랜잭션이 같은 키를 먼저 넣었다.
        }
    }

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

    /** 이미 열린 업무 트랜잭션 안에서 채번한다. 실패하면 그 트랜잭션이 함께 롤백된다. */
    public int nextInCurrentTransaction(String docType, String period) {
        return increase(docType, period);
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

    /** 채번과 커밋이 끝날 때까지 같은 키의 다른 채번을 기다린다. */
    public void withCounter(String docType, String period, Runnable action) {
        synchronized (guard(docType, period)) {
            action.run();
        }
    }

    private int inTransaction(String docType, String period) {
        synchronized (guard(docType, period)) {
            Integer value = transactionTemplate.execute(status -> increase(docType, period));
            return value == null ? 0 : value;
        }
    }

    private Object guard(String docType, String period) {
        return guards.computeIfAbsent(docType + '\u0000' + period, key -> new Object());
    }

    private int increase(String docType, String period) {
        DocumentSequence sequence = documentSequenceRepository
                .findForUpdate(docType, period)
                .orElseGet(() -> documentSequenceRepository.saveAndFlush(new DocumentSequence(docType, period)));
        return sequence.next();
    }
}
