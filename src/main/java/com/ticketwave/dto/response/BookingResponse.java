package com.ticketwave.dto.response;

import com.ticketwave.enums.BookingStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookingResponse {
    private Long bookingId;
    private String pnr;
    private String username;
    private Long scheduleId;
    private String origin;
    private String destination;
    private LocalDateTime departureTime;
    private BookingStatus status;
    private BigDecimal totalAmount;
    private LocalDateTime bookingTime;
    private List<BookingItemResponse> items;
}
