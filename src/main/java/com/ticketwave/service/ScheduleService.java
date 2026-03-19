package com.ticketwave.service;

import com.ticketwave.dto.request.ScheduleRequest;
import com.ticketwave.dto.response.ScheduleResponse;
import com.ticketwave.entity.Route;
import com.ticketwave.entity.Schedule;
import com.ticketwave.enums.SeatStatus;
import com.ticketwave.exception.ResourceNotFoundException;
import com.ticketwave.repository.RouteRepository;
import com.ticketwave.repository.ScheduleRepository;
import com.ticketwave.repository.SeatRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ScheduleService {

    private static final Logger log = LoggerFactory.getLogger(ScheduleService.class);

    private final ScheduleRepository scheduleRepository;
    private final RouteRepository routeRepository;
    private final SeatRepository seatRepository;

    public ScheduleService(ScheduleRepository scheduleRepository,
                           RouteRepository routeRepository,
                           SeatRepository seatRepository) {
        this.scheduleRepository = scheduleRepository;
        this.routeRepository = routeRepository;
        this.seatRepository = seatRepository;
    }

    public ScheduleResponse getById(Long id) {
        Schedule schedule = scheduleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Schedule not found with id: " + id));
        return toResponse(schedule);
    }

    public List<ScheduleResponse> getAll() {
        return scheduleRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public ScheduleResponse create(ScheduleRequest request) {
        Route route = routeRepository.findById(request.getRouteId())
                .orElseThrow(() -> new ResourceNotFoundException("Route not found with id: " + request.getRouteId()));

        Schedule schedule = Schedule.builder()
                .route(route)
                .departureTime(request.getDepartureTime())
                .arrivalTime(request.getArrivalTime())
                .baseFare(request.getBaseFare())
                .currency(request.getCurrency())
                .status(request.getStatus() != null ? request.getStatus() : "ACTIVE")
                .build();

        Schedule saved = scheduleRepository.save(schedule);
        log.info("Created schedule {} for route {}", saved.getScheduleId(), route.getRouteId());
        return toResponse(saved);
    }

    public ScheduleResponse update(Long id, ScheduleRequest request) {
        Schedule schedule = scheduleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Schedule not found with id: " + id));

        if (request.getDepartureTime() != null) schedule.setDepartureTime(request.getDepartureTime());
        if (request.getArrivalTime() != null) schedule.setArrivalTime(request.getArrivalTime());
        if (request.getBaseFare() != null) schedule.setBaseFare(request.getBaseFare());
        if (request.getCurrency() != null) schedule.setCurrency(request.getCurrency());
        if (request.getStatus() != null) schedule.setStatus(request.getStatus());

        return toResponse(scheduleRepository.save(schedule));
    }

    public void delete(Long id) {
        Schedule schedule = scheduleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Schedule not found with id: " + id));
        scheduleRepository.delete(schedule);
    }

    private ScheduleResponse toResponse(Schedule s) {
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
