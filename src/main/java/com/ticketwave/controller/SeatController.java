package com.ticketwave.controller;

import com.ticketwave.dto.request.SeatStatusUpdateRequest;
import com.ticketwave.dto.response.SeatResponse;
import com.ticketwave.service.SeatService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/seats")
public class SeatController {

    private static final Logger log = LoggerFactory.getLogger(SeatController.class);

    private final SeatService seatService;

    public SeatController(SeatService seatService) {
        this.seatService = seatService;
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('OPERATOR','ADMIN')")
    public ResponseEntity<SeatResponse> updateStatus(@PathVariable Long id,
                                                      @Valid @RequestBody SeatStatusUpdateRequest request) {
        log.info("Updating seat {} status to {}", id, request.getStatus());
        return ResponseEntity.ok(seatService.updateStatus(id, request));
    }
}
