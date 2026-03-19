package com.ticketwave.service;

import com.ticketwave.dto.request.BookingItemRequest;
import com.ticketwave.dto.request.BookingRequest;
import com.ticketwave.dto.response.BookingResponse;
import com.ticketwave.entity.*;
import com.ticketwave.enums.BookingStatus;
import com.ticketwave.enums.Role;
import com.ticketwave.enums.RouteType;
import com.ticketwave.enums.SeatStatus;
import com.ticketwave.exception.BookingConflictException;
import com.ticketwave.exception.ResourceNotFoundException;
import com.ticketwave.exception.UnauthorizedOperationException;
import com.ticketwave.repository.*;
import com.ticketwave.util.PnrGenerator;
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
class BookingServiceTest {

    @Mock private BookingRepository bookingRepository;
    @Mock private UserRepository userRepository;
    @Mock private ScheduleRepository scheduleRepository;
    @Mock private PassengerRepository passengerRepository;
    @Mock private SeatService seatService;
    @Mock private PnrGenerator pnrGenerator;

    @InjectMocks
    private BookingService bookingService;

    private User user;
    private Schedule schedule;
    private Seat seat;
    private Passenger passenger;

    @BeforeEach
    void setUp() {
        user = User.builder()
                .userId(1L).username("customer1").email("c1@test.com").role(Role.CUSTOMER)
                .build();

        Route route = Route.builder()
                .routeId(1L).type(RouteType.FLIGHT)
                .origin("Delhi").destination("Mumbai")
                .build();

        schedule = Schedule.builder()
                .scheduleId(1L).route(route)
                .departureTime(LocalDateTime.now().plusDays(1))
                .baseFare(new BigDecimal("1000.00"))
                .currency("INR").status("ACTIVE")
                .seats(new ArrayList<>()).bookings(new ArrayList<>())
                .build();

        seat = Seat.builder()
                .seatId(5L).schedule(schedule)
                .seatNumber("A1").seatClass("ECONOMY")
                .status(SeatStatus.AVAILABLE)
                .priceModifier(BigDecimal.ONE)
                .build();

        passenger = Passenger.builder()
                .passengerId(1L).user(user).fullName("John Doe")
                .build();
    }

    @Test
    void createBooking_withValidRequest_shouldReturnBookingResponse() {
        when(userRepository.findByUsername("customer1")).thenReturn(Optional.of(user));
        when(scheduleRepository.findById(1L)).thenReturn(Optional.of(schedule));
        when(pnrGenerator.generate()).thenReturn("ABC123");
        when(bookingRepository.save(any(Booking.class))).thenAnswer(inv -> {
            Booking b = inv.getArgument(0);
            b.setItems(new ArrayList<>());
            b.setPayments(new ArrayList<>());
            return b;
        });
        when(seatService.holdSeat(5L)).thenReturn(seat);
        when(passengerRepository.findById(1L)).thenReturn(Optional.of(passenger));

        BookingRequest request = BookingRequest.builder()
                .scheduleId(1L)
                .items(List.of(BookingItemRequest.builder().seatId(5L).passengerId(1L).build()))
                .build();

        BookingResponse response = bookingService.createBooking("customer1", request);

        assertThat(response.getPnr()).isEqualTo("ABC123");
        assertThat(response.getStatus()).isEqualTo(BookingStatus.INITIATED);
        verify(seatService).holdSeat(5L);
    }

    @Test
    void createBooking_withUnknownUser_shouldThrowNotFound() {
        when(userRepository.findByUsername("ghost")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> bookingService.createBooking("ghost", new BookingRequest()))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void confirmBooking_withInitiatedBooking_shouldConfirm() {
        Booking booking = buildBooking(BookingStatus.INITIATED);
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));
        when(bookingRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        BookingResponse response = bookingService.confirmBooking(1L);
        assertThat(response.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
        verify(seatService).confirmSeat(seat);
    }

    @Test
    void confirmBooking_withAlreadyConfirmed_shouldThrowConflict() {
        Booking booking = buildBooking(BookingStatus.CONFIRMED);
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));
        assertThatThrownBy(() -> bookingService.confirmBooking(1L))
                .isInstanceOf(BookingConflictException.class);
    }

    @Test
    void cancelBooking_withOwnBooking_shouldCancel() {
        Booking booking = buildBooking(BookingStatus.CONFIRMED);
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));
        when(bookingRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        BookingResponse response = bookingService.cancelBooking(1L, "customer1");
        assertThat(response.getStatus()).isEqualTo(BookingStatus.CANCELLED);
    }

    @Test
    void cancelBooking_withDifferentUser_shouldThrowUnauthorized() {
        Booking booking = buildBooking(BookingStatus.CONFIRMED);
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));
        assertThatThrownBy(() -> bookingService.cancelBooking(1L, "attacker"))
                .isInstanceOf(UnauthorizedOperationException.class);
    }

    @Test
    void cancelBooking_whenAlreadyCancelled_shouldThrowConflict() {
        Booking booking = buildBooking(BookingStatus.CANCELLED);
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));
        assertThatThrownBy(() -> bookingService.cancelBooking(1L, "customer1"))
                .isInstanceOf(BookingConflictException.class);
    }

        @Test
        void getById_withExistingBooking_shouldReturnResponse() {
                Booking booking = buildBooking(BookingStatus.CONFIRMED);
                when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));

                BookingResponse response = bookingService.getById(1L);

                assertThat(response.getBookingId()).isEqualTo(1L);
                assertThat(response.getPnr()).isEqualTo("ABC123");
                assertThat(response.getItems()).hasSize(1);
                assertThat(response.getItems().get(0).getPassengerName()).isEqualTo("John Doe");
        }

        @Test
        void getByUser_withExistingUser_shouldReturnBookings() {
                Booking booking = buildBooking(BookingStatus.CONFIRMED);
                when(userRepository.findByUsername("customer1")).thenReturn(Optional.of(user));
                when(bookingRepository.findByUser(user)).thenReturn(List.of(booking));

                List<BookingResponse> responses = bookingService.getByUser("customer1");

                assertThat(responses).hasSize(1);
                assertThat(responses.get(0).getUsername()).isEqualTo("customer1");
                assertThat(responses.get(0).getOrigin()).isEqualTo("Delhi");
        }

    @Test
    void confirmBooking_withNonExistentBooking_shouldThrowNotFound() {
        when(bookingRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> bookingService.confirmBooking(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Booking not found");
    }

    @Test
    void cancelBooking_whenSeatIsHeld_shouldReleaseSeat() {
        seat.setStatus(SeatStatus.HELD);
        Booking booking = buildBooking(BookingStatus.CONFIRMED);
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));
        when(bookingRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        BookingResponse response = bookingService.cancelBooking(1L, "customer1");

        assertThat(response.getStatus()).isEqualTo(BookingStatus.CANCELLED);
        verify(seatService).releaseSeat(seat);
    }

    @Test
    void getById_withNonExistentBooking_shouldThrowNotFound() {
        when(bookingRepository.findById(404L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> bookingService.getById(404L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Booking not found");
    }

    @Test
    void getByUser_withNonExistentUser_shouldThrowNotFound() {
        when(userRepository.findByUsername("ghost")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> bookingService.getByUser("ghost"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("User not found");
    }

    private Booking buildBooking(BookingStatus status) {
        BookingItem item = BookingItem.builder()
                .itemId(1L).seat(seat).passenger(passenger)
                .fare(new BigDecimal("1000.00")).build();

        Route route = Route.builder().routeId(1L).type(RouteType.FLIGHT)
                .origin("Delhi").destination("Mumbai").build();
        Schedule sch = Schedule.builder().scheduleId(1L).route(route)
                .departureTime(LocalDateTime.now().plusDays(1))
                .baseFare(new BigDecimal("1000.00")).currency("INR").build();

        return Booking.builder()
                .bookingId(1L).user(user).schedule(sch)
                .pnr("ABC123").status(status)
                .totalAmount(new BigDecimal("1000.00"))
                .items(new ArrayList<>(List.of(item)))
                .payments(new ArrayList<>())
                .build();
    }
}
