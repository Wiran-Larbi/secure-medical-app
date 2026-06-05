package com.microservices.app.dtos;

import com.microservices.app.models.ResultStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class LabResultResponse {

    private Long id;
    private String resultValue;
    private String unit;
    private String referenceRange;
    private ResultStatus status;
    private Instant resultDate;
    private String reportAttachmentUrl;
}
