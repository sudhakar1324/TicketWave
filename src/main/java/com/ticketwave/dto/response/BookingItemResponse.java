package com.ticketwave.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookingItemResponse {
    private Long itemId;
    private String seatNumber;
    private String seatClass;
    private String passengerName;
    private BigDecimal fare;
}
