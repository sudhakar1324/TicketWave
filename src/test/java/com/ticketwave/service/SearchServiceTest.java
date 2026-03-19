package com.ticketwave.service;

import com.ticketwave.dto.response.ScheduleResponse;
import com.ticketwave.entity.Route;
import com.ticketwave.entity.Schedule;
import com.ticketwave.enums.RouteType;
import com.ticketwave.enums.SeatStatus;
import com.ticketwave.repository.ScheduleRepository;
import com.ticketwave.repository.SeatRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SearchServiceTest {

    @Mock private ScheduleRepository scheduleRepository;
    @Mock private SeatRepository seatRepository;

    @InjectMocks
    private SearchService searchService;

    private Schedule schedule;

    @BeforeEach
    void setUp() {
        Route route = Route.builder()
                .routeId(1L).type(RouteType.FLIGHT)
                .origin("Delhi").destination("Mumbai").build();

        schedule = Schedule.builder()
                .scheduleId(1L).route(route)
                .departureTime(LocalDateTime.now().plusDays(1))
                .arrivalTime(LocalDateTime.now().plusDays(1).plusHours(2))
                .baseFare(new BigDecimal("3000.00"))
                .currency("INR").status("ACTIVE")
                .build();
    }

    @Test
    void search_withMatchingOriginAndDestination_shouldReturnResults() {
        when(scheduleRepository.searchSchedules(any(), any(), any(), any(), any()))
                .thenReturn(List.of(schedule));
        when(seatRepository.findByScheduleAndStatus(any(), any())).thenReturn(List.of());

        List<ScheduleResponse> results = searchService.search("Delhi", "Mumbai", null, null, null, null);

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getOrigin()).isEqualTo("Delhi");
        assertThat(results.get(0).getDestination()).isEqualTo("Mumbai");
    }

    @Test
    void search_withPriceFilter_shouldFilterResults() {
        when(scheduleRepository.searchSchedules(any(), any(), any(), any(), any()))
                .thenReturn(List.of(schedule));

        // Schedule base fare is 3000, filter max 2000 — filtered before seatRepository is called
        List<ScheduleResponse> results = searchService.search(null, null, null, null, null, new BigDecimal("2000.00"));

        assertThat(results).isEmpty();
    }

    @Test
    void search_withMinPriceFilter_shouldFilterResults() {
        when(scheduleRepository.searchSchedules(any(), any(), any(), any(), any()))
                .thenReturn(List.of(schedule));

        // Schedule base fare is 3000, filter min 4000 — filtered before seatRepository is called
        List<ScheduleResponse> results = searchService.search(null, null, null, null, new BigDecimal("4000.00"), null);

        assertThat(results).isEmpty();
    }

    @Test
    void search_withAllFiltersMatching_shouldReturnResults() {
        when(scheduleRepository.searchSchedules(any(), any(), any(), any(), any()))
                .thenReturn(List.of(schedule));
        when(seatRepository.findByScheduleAndStatus(any(), any())).thenReturn(List.of());

        List<ScheduleResponse> results = searchService.search(
                "Delhi", "Mumbai", LocalDate.now().plusDays(1),
                "FLIGHT", new BigDecimal("1000.00"), new BigDecimal("5000.00"));

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getBaseFare()).isEqualByComparingTo(new BigDecimal("3000.00"));
    }

    @Test
    void search_withNoResults_shouldReturnEmptyList() {
        when(scheduleRepository.searchSchedules(any(), any(), any(), any(), any()))
                .thenReturn(List.of());

        List<ScheduleResponse> results = searchService.search("NYC", "LA", null, null, null, null);

        assertThat(results).isEmpty();
    }
}
