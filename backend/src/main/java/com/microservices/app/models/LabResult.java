package com.microservices.app.models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Data
@NoArgsConstructor
@Table(name = "lab_results",
        uniqueConstraints = {
                @UniqueConstraint(columnNames = "lab_order_id")
        })
public class LabResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(nullable = false)
    private String resultValue;

    @Column(nullable = false)
    private String unit;

    private String referenceRange;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ResultStatus status = ResultStatus.PRELIMINARY;

    @Column(nullable = false)
    private Instant resultDate;

    private String reportAttachmentUrl;

    @Column(length = 500)
    private String correctionReason;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lab_order_id", nullable = false, unique = true)
    @JsonIgnore
    @ToString.Exclude
    private LabOrder labOrder;

    @CreationTimestamp
    @Column(updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    private Instant updatedAt;

    public LabResult(String resultValue, String unit, String referenceRange,
                    ResultStatus status, Instant resultDate, String reportAttachmentUrl,
                    LabOrder labOrder) {
        this.resultValue = resultValue;
        this.unit = unit;
        this.referenceRange = referenceRange;
        this.status = status;
        this.resultDate = resultDate;
        this.reportAttachmentUrl = reportAttachmentUrl;
        this.labOrder = labOrder;
    }
}
