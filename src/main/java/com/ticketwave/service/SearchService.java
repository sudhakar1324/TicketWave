package com.ticketwave.service;

import com.ticketwave.dto.response.ScheduleResponse;
import com.ticketwave.entity.Schedule;
import com.ticketwave.enums.SeatStatus;
import com.ticketwave.repository.ScheduleRepository;
import com.ticketwave.repository.SeatRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class SearchService {

    private final ScheduleRepository scheduleRepository;
    private final SeatRepository seatRepository;

    public SearchService(ScheduleRepository scheduleRepository, SeatRepository seatRepository) {
        this.scheduleRepository = scheduleRepository;
        this.seatRepository = seatRepository;
    }

    public List<ScheduleResponse> search(String origin, String destination,
                                          LocalDate date, String type,
                                          BigDecimal minPrice, BigDecimal maxPrice) {
        LocalDateTime from = date != null ? date.atStartOfDay() : null;
        LocalDateTime to = date != null ? date.plusDays(1).atStartOfDay() : null;

        List<Schedule> schedules = scheduleRepository.searchSchedules(origin, destination, from, to, type);

        return schedules.stream()
                .filter(s -> minPrice == null || s.getBaseFare().compareTo(minPrice) >= 0)
                .filter(s -> maxPrice == null || s.getBaseFare().compareTo(maxPrice) <= 0)
                .map(s -> toResponse(s))
                .collect(Collectors.toList());
    }

    public ScheduleResponse toResponse(Schedule s) {
        int available = seatRepository.findByScheduleAndStatus(s, SeatStatus.AVAILABLE).size();
        return ScheduleResponse.builder()
                .scheduleId(s.getScheduleId())
                .routeId(s.getRoute().getRouteId())
                .origin(s.getRoute().getOrigin())
                .destination(s.getRoute().getDestination())
                .routeType(s.getRoute().getType().name())
                .departureTime(s.getDepartureTime())
                .arrivalTime(s.getArrivalTime())
                .baseFare(s.getBaseFare())
                .currency(s.getCurrency())
                .status(s.getStatus())
                .availableSeats(available)
                .build();
    }
}
