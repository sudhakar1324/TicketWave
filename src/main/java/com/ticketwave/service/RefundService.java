package com.ticketwave.service;

import com.ticketwave.dto.request.RefundRequest;
import com.ticketwave.dto.response.RefundResponse;
import com.ticketwave.entity.Booking;
import com.ticketwave.entity.Payment;
import com.ticketwave.entity.Refund;
import com.ticketwave.entity.User;
import com.ticketwave.enums.BookingStatus;
import com.ticketwave.enums.PaymentStatus;
import com.ticketwave.exception.PaymentException;
import com.ticketwave.exception.ResourceNotFoundException;
import com.ticketwave.repository.BookingRepository;
import com.ticketwave.repository.PaymentRepository;
import com.ticketwave.repository.RefundRepository;
import com.ticketwave.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class RefundService {

    private static final Logger log = LoggerFactory.getLogger(RefundService.class);

    private final RefundRepository refundRepository;
    private final PaymentRepository paymentRepository;
    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;
    private final BookingService bookingService;
    private final NotificationService notificationService;

    public RefundService(RefundRepository refundRepository,
                         PaymentRepository paymentRepository,
                         BookingRepository bookingRepository,
                         UserRepository userRepository,
                         BookingService bookingService,
                         NotificationService notificationService) {
        this.refundRepository = refundRepository;
        this.paymentRepository = paymentRepository;
        this.bookingRepository = bookingRepository;
        this.userRepository = userRepository;
        this.bookingService = bookingService;
        this.notificationService = notificationService;
    }

    @Transactional
    public RefundResponse initiateRefund(Long bookingId, RefundRequest request, String processedByUsername) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + bookingId));

        if (booking.getStatus() != BookingStatus.CONFIRMED && booking.getStatus() != BookingStatus.CANCELLED) {
            throw new PaymentException("Booking must be CONFIRMED or CANCELLED to initiate a refund");
        }

        List<Payment> payments = paymentRepository.findByBooking(booking);
        Payment payment = payments.stream()
                .filter(p -> p.getStatus() == PaymentStatus.COMPLETED)
                .findFirst()
                .orElseThrow(() -> new PaymentException("No completed payment found for booking: " + bookingId));

        if (request.getAmount().compareTo(payment.getAmount()) > 0) {
            throw new PaymentException("Refund amount " + request.getAmount() +
                    " exceeds payment amount " + payment.getAmount());
        }

        User processedBy = userRepository.findByUsername(processedByUsername)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + processedByUsername));

        Refund refund = Refund.builder()
                .payment(payment)
                .amount(request.getAmount())
                .policyCode(request.getPolicyCode())
                .processedBy(processedBy)
                .processedAt(LocalDateTime.now())
                .build();

        Refund saved = refundRepository.save(refund);

        payment.setStatus(PaymentStatus.REFUNDED);
        paymentRepository.save(payment);

        // Cancel booking if not already cancelled
        if (booking.getStatus() != BookingStatus.CANCELLED) {
            bookingService.cancelBooking(bookingId, booking.getUser().getUsername());
        }

        notificationService.sendRefundConfirmation(saved);
        log.info("Refund {} processed for booking PNR {} by {}", saved.getRefundId(), booking.getPnr(), processedByUsername);

        return toResponse(saved);
    }

    public List<RefundResponse> getByBooking(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + bookingId));

        List<Payment> payments = paymentRepository.findByBooking(booking);
        return payments.stream()
                .flatMap(p -> refundRepository.findByPayment(p).stream())
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    private RefundResponse toResponse(Refund r) {
        return RefundResponse.builder()
                .refundId(r.getRefundId())
                .paymentId(r.getPayment().getPaymentId())
                .amount(r.getAmount())
                .policyCode(r.getPolicyCode())
                .processedBy(r.getProcessedBy() != null ? r.getProcessedBy().getUsername() : null)
                .processedAt(r.getProcessedAt())
                .build();
    }
}
