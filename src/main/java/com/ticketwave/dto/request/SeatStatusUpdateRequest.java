package com.ticketwave.dto.request;

import com.ticketwave.enums.SeatStatus;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SeatStatusUpdateRequest {

    @NotNull(message = "Seat status is required")
    private SeatStatus status;
}
