package com.ticketwave.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RefundResponse {
    private Long refundId;
    private Long paymentId;
    private BigDecimal amount;
    private String policyCode;
    private String processedBy;
    private LocalDateTime processedAt;
}
