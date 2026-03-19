package com.ticketwave.controller;

import com.ticketwave.dto.request.PaymentRequest;
import com.ticketwave.dto.response.PaymentResponse;
import com.ticketwave.service.PaymentService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
public class PaymentController {

    private static final Logger log = LoggerFactory.getLogger(PaymentController.class);

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/{id}/payments")
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    public ResponseEntity<PaymentResponse> recordPayment(@PathVariable Long id,
                                                          @Valid @RequestBody PaymentRequest request) {
        log.info("Recording payment for booking {}", id);
        return ResponseEntity.status(201).body(paymentService.recordPayment(id, request));
    }

    @GetMapping("/{id}/payments")
    @PreAuthorize("hasAnyRole('CUSTOMER','SUPPORT','ADMIN')")
    public ResponseEntity<List<PaymentResponse>> getPayments(@PathVariable Long id) {
        return ResponseEntity.ok(paymentService.getByBooking(id));
    }
}
