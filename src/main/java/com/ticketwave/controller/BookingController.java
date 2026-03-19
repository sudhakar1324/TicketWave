package com.ticketwave.controller;

import com.ticketwave.dto.request.BookingRequest;
import com.ticketwave.dto.response.BookingResponse;
import com.ticketwave.service.BookingService;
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
public class BookingController {

    private static final Logger log = LoggerFactory.getLogger(BookingController.class);

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    public ResponseEntity<BookingResponse> createBooking(@Valid @RequestBody BookingRequest request,
                                                          Principal principal) {
        log.info("Creating booking for user {}", principal.getName());
        return ResponseEntity.status(201).body(bookingService.createBooking(principal.getName(), request));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('CUSTOMER','SUPPORT','ADMIN')")
    public ResponseEntity<BookingResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(bookingService.getById(id));
    }

    @GetMapping("/my")
    @PreAuthorize("hasAnyRole('CUSTOMER','ADMIN')")
    public ResponseEntity<List<BookingResponse>> getMyBookings(Principal principal) {
        return ResponseEntity.ok(bookingService.getByUser(principal.getName()));
    }

    @PutMapping("/{id}/confirm")
    @PreAuthorize("hasAnyRole('ADMIN','SUPPORT')")
    public ResponseEntity<BookingResponse> confirm(@PathVariable Long id) {
        log.info("Manually confirming booking {}", id);
        return ResponseEntity.ok(bookingService.confirmBooking(id));
    }

    @PutMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('CUSTOMER','SUPPORT','ADMIN')")
    public ResponseEntity<BookingResponse> cancel(@PathVariable Long id, Principal principal) {
        log.info("Cancelling booking {} by {}", id, principal.getName());
        return ResponseEntity.ok(bookingService.cancelBooking(id, principal.getName()));
    }
}
