package com.ticketwave.controller;

import com.ticketwave.dto.request.RefundRequest;
import com.ticketwave.dto.response.RefundResponse;
import com.ticketwave.service.RefundService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/bookings")
public class RefundController {

    private static final Logger log = LoggerFactory.getLogger(RefundController.class);

    private final RefundService refundService;

    public RefundController(RefundService refundService) {
        this.refundService = refundService;
    }

    @PostMapping("/{id}/refunds")
    @PreAuthorize("hasAnyRole('CUSTOMER','SUPPORT','ADMIN')")
    public ResponseEntity<RefundResponse> initiateRefund(@PathVariable Long id,
                                                           @Valid @RequestBody RefundRequest request,
                                                           Principal principal) {
        log.info("Refund initiated for booking {} by {}", id, principal.getName());
        return ResponseEntity.status(201).body(refundService.initiateRefund(id, request, principal.getName()));
    }

    @GetMapping("/{id}/refunds")
    @PreAuthorize("hasAnyRole('CUSTOMER','SUPPORT','ADMIN')")
    public ResponseEntity<List<RefundResponse>> getRefunds(@PathVariable Long id) {
        return ResponseEntity.ok(refundService.getByBooking(id));
    }
}
