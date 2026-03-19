package com.ticketwave.service;

import com.ticketwave.dto.request.PaymentRequest;
import com.ticketwave.dto.response.PaymentResponse;
import com.ticketwave.entity.Booking;
import com.ticketwave.entity.Payment;
import com.ticketwave.enums.BookingStatus;
import com.ticketwave.enums.PaymentStatus;
import com.ticketwave.exception.BookingConflictException;
import com.ticketwave.exception.PaymentException;
import com.ticketwave.exception.ResourceNotFoundException;
import com.ticketwave.repository.BookingRepository;
import com.ticketwave.repository.PaymentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentRepository paymentRepository;
    private final BookingRepository bookingRepository;
    private final BookingService bookingService;
    private final NotificationService notificationService;

    public PaymentService(PaymentRepository paymentRepository,
                          BookingRepository bookingRepository,
                          BookingService bookingService,
                          NotificationService notificationService) {
        this.paymentRepository = paymentRepository;
        this.bookingRepository = bookingRepository;
        this.bookingService = bookingService;
        this.notificationService = notificationService;
    }

    @Transactional
    public PaymentResponse recordPayment(Long bookingId, PaymentRequest request) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + bookingId));

        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new BookingConflictException("Cannot pay for a cancelled booking");
        }
        if (booking.getStatus() == BookingStatus.CONFIRMED) {
            throw new BookingConflictException("Booking is already confirmed and paid");
        }

        if (request.getAmount().compareTo(booking.getTotalAmount()) < 0) {
            throw new PaymentException("Payment amount " + request.getAmount() +
                    " is less than booking total " + booking.getTotalAmount());
        }

        Payment payment = Payment.builder()
                .booking(booking)
                .amount(request.getAmount())
                .method(request.getMethod())
                .reference(request.getReference())
                .status(PaymentStatus.COMPLETED)
                .paidAt(LocalDateTime.now())
                .build();

        Payment saved = paymentRepository.save(payment);
        log.info("Payment {} recorded for booking PNR {}", saved.getPaymentId(), booking.getPnr());

        // Confirm the booking after successful payment
        bookingService.confirmBooking(bookingId);

        // Reload booking after confirmation to include latest state
        Booking confirmedBooking = bookingRepository.findById(bookingId).orElseThrow();
        notificationService.sendETicket(confirmedBooking);

        return toResponse(saved);
    }

    public List<PaymentResponse> getByBooking(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + bookingId));
        return paymentRepository.findByBooking(booking).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public PaymentResponse toResponse(Payment p) {
        return PaymentResponse.builder()
                .paymentId(p.getPaymentId())
                .bookingId(p.getBooking().getBookingId())
                .amount(p.getAmount())
                .method(p.getMethod())
                .reference(p.getReference())
                .status(p.getStatus())
                .paidAt(p.getPaidAt())
                .build();
    }
}
