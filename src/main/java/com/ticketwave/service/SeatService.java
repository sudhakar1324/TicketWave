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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class SeatService {

    private static final Logger log = LoggerFactory.getLogger(SeatService.class);
    private static final int HOLD_DURATION_MINUTES = 10;

    private final SeatRepository seatRepository;
    private final ScheduleRepository scheduleRepository;

    public SeatService(SeatRepository seatRepository, ScheduleRepository scheduleRepository) {
        this.seatRepository = seatRepository;
        this.scheduleRepository = scheduleRepository;
    }

    public List<SeatResponse> getBySchedule(Long scheduleId) {
        Schedule schedule = scheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new ResourceNotFoundException("Schedule not found: " + scheduleId));
        return seatRepository.findBySchedule(schedule).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional
    public Seat holdSeat(Long seatId) {
        Seat seat = seatRepository.findById(seatId)
                .orElseThrow(() -> new ResourceNotFoundException("Seat not found: " + seatId));

        if (seat.getStatus() != SeatStatus.AVAILABLE) {
            throw new SeatNotAvailableException("Seat " + seat.getSeatNumber() + " is not available (status: " + seat.getStatus() + ")");
        }

        seat.setStatus(SeatStatus.HELD);
        seat.setHeldUntil(LocalDateTime.now().plusMinutes(HOLD_DURATION_MINUTES));
        return seatRepository.save(seat);
    }

    @Transactional
    public void confirmSeat(Seat seat) {
        seat.setStatus(SeatStatus.BOOKED);
        seat.setHeldUntil(null);
        seatRepository.save(seat);
    }

    @Transactional
    public void releaseSeat(Seat seat) {
        seat.setStatus(SeatStatus.AVAILABLE);
        seat.setHeldUntil(null);
        seatRepository.save(seat);
    }

    @Transactional
    public SeatResponse updateStatus(Long seatId, SeatStatusUpdateRequest request) {
        Seat seat = seatRepository.findById(seatId)
                .orElseThrow(() -> new ResourceNotFoundException("Seat not found: " + seatId));
        seat.setStatus(request.getStatus());
        if (request.getStatus() == SeatStatus.AVAILABLE) {
            seat.setHeldUntil(null);
        }
        return toResponse(seatRepository.save(seat));
    }

    @Scheduled(fixedRate = 60_000)
    @Transactional
    public void releaseExpiredHolds() {
        List<Seat> expired = seatRepository.findByStatusAndHeldUntilBefore(SeatStatus.HELD, LocalDateTime.now());
        if (!expired.isEmpty()) {
            expired.forEach(seat -> {
                seat.setStatus(SeatStatus.AVAILABLE);
                seat.setHeldUntil(null);
            });
            seatRepository.saveAll(expired);
            log.info("Released {} expired seat holds", expired.size());
        }
    }

    private SeatResponse toResponse(Seat seat) {
        BigDecimal modifier = seat.getPriceModifier() != null ? seat.getPriceModifier() : BigDecimal.ONE;
        BigDecimal baseFare = seat.getSchedule().getBaseFare();
        BigDecimal effectivePrice = baseFare.multiply(modifier);

        return SeatResponse.builder()
                .seatId(seat.getSeatId())
                .seatNumber(seat.getSeatNumber())
                .seatClass(seat.getSeatClass())
                .status(seat.getStatus())
                .priceModifier(seat.getPriceModifier())
                .effectivePrice(effectivePrice)
                .heldUntil(seat.getHeldUntil())
                .build();
    }
}
