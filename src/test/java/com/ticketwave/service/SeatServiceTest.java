package com.ticketwave.service;

import com.ticketwave.dto.request.SeatStatusUpdateRequest;
import com.ticketwave.dto.response.SeatResponse;
import com.ticketwave.entity.Schedule;
import com.ticketwave.entity.Seat;
import com.ticketwave.enums.SeatStatus;
import com.ticketwave.exception.ResourceNotFoundException;
import com.ticketwave.exception.SeatNotAvailableException;
import com.ticketwave.repository.ScheduleRepository;
import com.ticketwave.repository.SeatRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SeatServiceTest {

    @Mock private SeatRepository seatRepository;
    @Mock private ScheduleRepository scheduleRepository;

    @InjectMocks
    private SeatService seatService;

    private Schedule schedule;
    private Seat availableSeat;

    @BeforeEach
    void setUp() {
        schedule = Schedule.builder()
                .scheduleId(1L)
                .baseFare(new BigDecimal("500.00"))
                .build();

        availableSeat = Seat.builder()
                .seatId(10L)
                .schedule(schedule)
                .seatNumber("A1")
                .seatClass("ECONOMY")
                .status(SeatStatus.AVAILABLE)
                .priceModifier(BigDecimal.ONE)
                .build();
    }

    @Test
    void holdSeat_withAvailableSeat_shouldSetHeldStatus() {
        when(seatRepository.findById(10L)).thenReturn(Optional.of(availableSeat));
        when(seatRepository.save(any(Seat.class))).thenAnswer(inv -> inv.getArgument(0));

        Seat result = seatService.holdSeat(10L);

        assertThat(result.getStatus()).isEqualTo(SeatStatus.HELD);
        assertThat(result.getHeldUntil()).isAfter(LocalDateTime.now());
        verify(seatRepository).save(availableSeat);
    }

    @Test
    void holdSeat_withHeldSeat_shouldThrowSeatNotAvailable() {
        availableSeat.setStatus(SeatStatus.HELD);
        when(seatRepository.findById(10L)).thenReturn(Optional.of(availableSeat));

        assertThatThrownBy(() -> seatService.holdSeat(10L))
                .isInstanceOf(SeatNotAvailableException.class)
                .hasMessageContaining("not available");
    }

    @Test
    void holdSeat_withBookedSeat_shouldThrowSeatNotAvailable() {
        availableSeat.setStatus(SeatStatus.BOOKED);
        when(seatRepository.findById(10L)).thenReturn(Optional.of(availableSeat));

        assertThatThrownBy(() -> seatService.holdSeat(10L))
                .isInstanceOf(SeatNotAvailableException.class);
    }

    @Test
    void holdSeat_withNonExistentSeat_shouldThrowNotFound() {
        when(seatRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> seatService.holdSeat(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void confirmSeat_shouldSetBookedStatus() {
        availableSeat.setStatus(SeatStatus.HELD);
        when(seatRepository.save(any(Seat.class))).thenAnswer(inv -> inv.getArgument(0));

        seatService.confirmSeat(availableSeat);

        assertThat(availableSeat.getStatus()).isEqualTo(SeatStatus.BOOKED);
        assertThat(availableSeat.getHeldUntil()).isNull();
    }

    @Test
    void releaseSeat_shouldSetAvailableStatus() {
        availableSeat.setStatus(SeatStatus.HELD);
        when(seatRepository.save(any(Seat.class))).thenAnswer(inv -> inv.getArgument(0));

        seatService.releaseSeat(availableSeat);

        assertThat(availableSeat.getStatus()).isEqualTo(SeatStatus.AVAILABLE);
        assertThat(availableSeat.getHeldUntil()).isNull();
    }

    @Test
    void releaseExpiredHolds_shouldReleaseExpiredSeats() {
        Seat expiredSeat = Seat.builder()
                .seatId(20L)
                .status(SeatStatus.HELD)
                .heldUntil(LocalDateTime.now().minusMinutes(5))
                .build();

        when(seatRepository.findByStatusAndHeldUntilBefore(eq(SeatStatus.HELD), any(LocalDateTime.class)))
                .thenReturn(List.of(expiredSeat));
        when(seatRepository.saveAll(any())).thenAnswer(inv -> inv.getArgument(0));

        seatService.releaseExpiredHolds();

        assertThat(expiredSeat.getStatus()).isEqualTo(SeatStatus.AVAILABLE);
        assertThat(expiredSeat.getHeldUntil()).isNull();
        verify(seatRepository).saveAll(any());
    }

    @Test
    void releaseExpiredHolds_withNoExpiredSeats_shouldDoNothing() {
        when(seatRepository.findByStatusAndHeldUntilBefore(any(), any())).thenReturn(List.of());
        seatService.releaseExpiredHolds();
        verify(seatRepository, never()).saveAll(any());
    }

    @Test
    void getBySchedule_withExistingSchedule_shouldReturnSeatResponses() {
        availableSeat.setPriceModifier(new BigDecimal("1.50"));
        availableSeat.setHeldUntil(LocalDateTime.now().plusMinutes(5));
        when(scheduleRepository.findById(1L)).thenReturn(Optional.of(schedule));
        when(seatRepository.findBySchedule(schedule)).thenReturn(List.of(availableSeat));

        List<SeatResponse> responses = seatService.getBySchedule(1L);

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).getSeatNumber()).isEqualTo("A1");
        assertThat(responses.get(0).getEffectivePrice()).isEqualByComparingTo(new BigDecimal("750.000"));
        assertThat(responses.get(0).getHeldUntil()).isNotNull();
    }

    @Test
    void getBySchedule_withUnknownSchedule_shouldThrowNotFound() {
        when(scheduleRepository.findById(77L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> seatService.getBySchedule(77L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Schedule not found");
    }

    @Test
    void updateStatus_toAvailable_shouldClearHeldUntil() {
        availableSeat.setStatus(SeatStatus.HELD);
        availableSeat.setHeldUntil(LocalDateTime.now().plusMinutes(5));
        when(seatRepository.findById(10L)).thenReturn(Optional.of(availableSeat));
        when(seatRepository.save(any(Seat.class))).thenAnswer(inv -> inv.getArgument(0));

        SeatStatusUpdateRequest request = SeatStatusUpdateRequest.builder()
                .status(SeatStatus.AVAILABLE)
                .build();

        SeatResponse response = seatService.updateStatus(10L, request);

        assertThat(response.getStatus()).isEqualTo(SeatStatus.AVAILABLE);
        assertThat(response.getHeldUntil()).isNull();
    }

    @Test
    void updateStatus_withUnknownSeat_shouldThrowNotFound() {
        when(seatRepository.findById(404L)).thenReturn(Optional.empty());

        SeatStatusUpdateRequest request = SeatStatusUpdateRequest.builder()
                .status(SeatStatus.BOOKED)
                .build();

        assertThatThrownBy(() -> seatService.updateStatus(404L, request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Seat not found");
    }

    @Test
    void updateStatus_toNonAvailable_shouldNotClearHeldUntil() {
        LocalDateTime holdTime = LocalDateTime.now().plusMinutes(5);
        availableSeat.setStatus(SeatStatus.HELD);
        availableSeat.setHeldUntil(holdTime);
        when(seatRepository.findById(10L)).thenReturn(Optional.of(availableSeat));
        when(seatRepository.save(any(Seat.class))).thenAnswer(inv -> inv.getArgument(0));

        SeatStatusUpdateRequest request = SeatStatusUpdateRequest.builder()
                .status(SeatStatus.BOOKED)
                .build();

        SeatResponse response = seatService.updateStatus(10L, request);

        assertThat(response.getStatus()).isEqualTo(SeatStatus.BOOKED);
        assertThat(availableSeat.getHeldUntil()).isEqualTo(holdTime);
    }

    @Test
    void getBySchedule_withNullPriceModifier_shouldDefaultToBaseFare() {
        availableSeat.setPriceModifier(null);
        when(scheduleRepository.findById(1L)).thenReturn(Optional.of(schedule));
        when(seatRepository.findBySchedule(schedule)).thenReturn(List.of(availableSeat));

        List<SeatResponse> responses = seatService.getBySchedule(1L);

        assertThat(responses).hasSize(1);
        // null priceModifier falls back to BigDecimal.ONE, so effectivePrice == baseFare
        assertThat(responses.get(0).getEffectivePrice())
                .isEqualByComparingTo(new BigDecimal("500.00"));
    }
}
