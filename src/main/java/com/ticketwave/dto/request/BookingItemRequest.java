package com.ticketwave.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookingItemRequest {

    @NotNull(message = "Seat ID is required")
    private Long seatId;

    @NotNull(message = "Passenger ID is required")
    private Long passengerId;
}
