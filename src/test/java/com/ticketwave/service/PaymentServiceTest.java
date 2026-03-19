package com.ticketwave.service;

import com.ticketwave.dto.request.PaymentRequest;
import com.ticketwave.dto.response.PaymentResponse;
import com.ticketwave.entity.*;
import com.ticketwave.enums.*;
import com.ticketwave.exception.BookingConflictException;
import com.ticketwave.exception.PaymentException;
import com.ticketwave.exception.ResourceNotFoundException;
import com.ticketwave.repository.BookingRepository;
import com.ticketwave.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock private PaymentRepository paymentRepository;
    @Mock private BookingRepository bookingRepository;
    @Mock private BookingService bookingService;
    @Mock private NotificationService notificationService;

    @InjectMocks
    private PaymentService paymentService;

    private Booking booking;

    @BeforeEach
    void setUp() {
        User user = User.builder()
                .userId(1L).username("customer1").email("c@test.com").role(Role.CUSTOMER).build();
        Route route = Route.builder().routeId(1L).type(RouteType.FLIGHT)
                .origin("A").destination("B").build();
        Schedule schedule = Schedule.builder().scheduleId(1L).route(route)
                .departureTime(LocalDateTime.now().plusDays(1))
                .baseFare(new BigDecimal("1000.00")).currency("INR").build();

        booking = Booking.builder()
                .bookingId(1L).user(user).schedule(schedule)
                .pnr("XYZ789").status(BookingStatus.INITIATED)
                .totalAmount(new BigDecimal("1000.00"))
                .items(new ArrayList<>()).payments(new ArrayList<>())
                .build();
    }

    @Test
    void recordPayment_withValidPayment_shouldReturnResponse() {
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> {
            Payment p = inv.getArgument(0);
            p.setPaymentId(1L);
            return p;
        });
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking)); // second call in confirmBooking
        when(bookingService.confirmBooking(1L)).thenReturn(null);

        PaymentRequest request = PaymentRequest.builder()
                .amount(new BigDecimal("1000.00"))
                .method(PaymentMethod.CREDIT_CARD)
                .reference("REF-001")
                .build();

        PaymentResponse response = paymentService.recordPayment(1L, request);

        assertThat(response.getAmount()).isEqualByComparingTo(new BigDecimal("1000.00"));
        assertThat(response.getStatus()).isEqualTo(PaymentStatus.COMPLETED);
        verify(bookingService).confirmBooking(1L);
        verify(notificationService).sendETicket(any(Booking.class));
    }

    @Test
    void recordPayment_forCancelledBooking_shouldThrowConflict() {
        booking.setStatus(BookingStatus.CANCELLED);
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> paymentService.recordPayment(1L, new PaymentRequest()))
                .isInstanceOf(BookingConflictException.class)
                .hasMessageContaining("cancelled");
    }

    @Test
    void recordPayment_forAlreadyConfirmedBooking_shouldThrowConflict() {
        booking.setStatus(BookingStatus.CONFIRMED);
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));

        assertThatThrownBy(() -> paymentService.recordPayment(1L, new PaymentRequest()))
                .isInstanceOf(BookingConflictException.class)
                .hasMessageContaining("confirmed");
    }

    @Test
    void recordPayment_withInsufficientAmount_shouldThrowPaymentException() {
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));

        PaymentRequest request = PaymentRequest.builder()
                .amount(new BigDecimal("500.00"))
                .method(PaymentMethod.DEBIT_CARD)
                .reference("REF-002")
                .build();

        assertThatThrownBy(() -> paymentService.recordPayment(1L, request))
                .isInstanceOf(PaymentException.class)
                .hasMessageContaining("less than");
    }

        @Test
        void getByBooking_withExistingBooking_shouldReturnPayments() {
                Payment payment = Payment.builder()
                                .paymentId(9L)
                                .booking(booking)
                                .amount(new BigDecimal("1000.00"))
                                .method(PaymentMethod.UPI)
                                .reference("UPI-123")
                                .status(PaymentStatus.COMPLETED)
                                .paidAt(LocalDateTime.now())
                                .build();
                when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));
                when(paymentRepository.findByBooking(booking)).thenReturn(List.of(payment));

                List<PaymentResponse> responses = paymentService.getByBooking(1L);

                assertThat(responses).hasSize(1);
                assertThat(responses.get(0).getBookingId()).isEqualTo(1L);
                assertThat(responses.get(0).getReference()).isEqualTo("UPI-123");
        }

        @Test
        void getByBooking_withUnknownBooking_shouldThrowNotFound() {
                when(bookingRepository.findById(99L)).thenReturn(Optional.empty());

                assertThatThrownBy(() -> paymentService.getByBooking(99L))
                                .isInstanceOf(ResourceNotFoundException.class)
                                .hasMessageContaining("Booking not found");
        }
}
