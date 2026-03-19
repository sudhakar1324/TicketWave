package com.ticketwave.dto.response;

import com.ticketwave.enums.SeatStatus;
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
public class SeatResponse {
    private Long seatId;
    private String seatNumber;
    private String seatClass;
    private SeatStatus status;
    private BigDecimal priceModifier;
    private BigDecimal effectivePrice;
    private LocalDateTime heldUntil;
}
