package com.ticketwave.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ticketwave.dto.request.BookingItemRequest;
import com.ticketwave.dto.request.BookingRequest;
import com.ticketwave.dto.response.BookingResponse;
import com.ticketwave.enums.BookingStatus;
import com.ticketwave.security.JwtAuthFilter;
import com.ticketwave.service.BookingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(
    value = BookingController.class,
    excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = JwtAuthFilter.class)
)
@Import(com.ticketwave.config.TestSecurityConfig.class)
class BookingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private BookingService bookingService;

    @Test
    @WithMockUser(username = "customer1", roles = "CUSTOMER")
    void createBooking_withCustomerRole_shouldReturn201() throws Exception {
        BookingRequest request = BookingRequest.builder()
                .scheduleId(1L)
                .items(List.of(BookingItemRequest.builder().seatId(1L).passengerId(1L).build()))
                .build();

        BookingResponse response = BookingResponse.builder()
                .bookingId(1L)
                .pnr("ABC123")
                .username("customer1")
                .scheduleId(1L)
                .origin("Delhi")
                .destination("Mumbai")
                .departureTime(LocalDateTime.now().plusDays(1))
                .status(BookingStatus.INITIATED)
                .totalAmount(new BigDecimal("1000.00"))
                .items(List.of())
                .build();

        when(bookingService.createBooking(eq("customer1"), any(BookingRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/bookings")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pnr").value("ABC123"))
                .andExpect(jsonPath("$.status").value("INITIATED"));
    }

    @Test
    void createBooking_withoutAuth_shouldReturn403() throws Exception {
        BookingRequest request = BookingRequest.builder()
                .scheduleId(1L)
                .items(List.of(BookingItemRequest.builder().seatId(1L).passengerId(1L).build()))
                .build();

        mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "customer1", roles = "CUSTOMER")
    void getBookingById_withCustomerRole_shouldReturn200() throws Exception {
        BookingResponse response = BookingResponse.builder()
                .bookingId(1L).pnr("DEF456")
                .status(BookingStatus.CONFIRMED)
                .items(List.of()).build();

        when(bookingService.getById(1L)).thenReturn(response);

        mockMvc.perform(get("/api/bookings/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pnr").value("DEF456"));
    }

    @Test
    @WithMockUser(username = "user1", roles = "USER")
    void createBooking_withUserRole_shouldReturn403() throws Exception {
        BookingRequest request = BookingRequest.builder()
                .scheduleId(1L)
                .items(List.of(BookingItemRequest.builder().seatId(1L).passengerId(1L).build()))
                .build();

        mockMvc.perform(post("/api/bookings")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "customer1", roles = "CUSTOMER")
    void cancelBooking_withCustomerRole_shouldReturn200() throws Exception {
        BookingResponse response = BookingResponse.builder()
                .bookingId(1L).pnr("GHI789")
                .status(BookingStatus.CANCELLED)
                .items(List.of()).build();

        when(bookingService.cancelBooking(eq(1L), eq("customer1"))).thenReturn(response);

        mockMvc.perform(put("/api/bookings/1/cancel")
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }
}
