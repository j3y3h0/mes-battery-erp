package com.batteryerp.erp.common.document;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.io.Serializable;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "document_sequence")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DocumentSequence {

    @EmbeddedId
    private Key id;

    @Column(name = "last_no", nullable = false)
    private int lastNo;

    public DocumentSequence(String docType, String period) {
        this.id = new Key(docType, period);
        this.lastNo = 0;
    }

    public int next() {
        lastNo += 1;
        return lastNo;
    }

    @Getter
    @Embeddable
    @NoArgsConstructor(access = AccessLevel.PROTECTED)
    @AllArgsConstructor
    @EqualsAndHashCode
    public static class Key implements Serializable {
        @Column(name = "doc_type", length = 30)
        private String docType;

        @Column(length = 8)
        private String period;
    }
}
