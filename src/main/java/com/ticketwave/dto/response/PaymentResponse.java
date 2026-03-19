package com.ticketwave.dto.response;

import com.ticketwave.enums.PaymentMethod;
import com.ticketwave.enums.PaymentStatus;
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
public class PaymentResponse {
    private Long paymentId;
    private Long bookingId;
    private BigDecimal amount;
    private PaymentMethod method;
    private String reference;
    private PaymentStatus status;
    private LocalDateTime paidAt;
}
