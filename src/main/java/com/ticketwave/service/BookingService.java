package com.ticketwave.service;

import com.ticketwave.dto.request.BookingItemRequest;
import com.ticketwave.dto.request.BookingRequest;
import com.ticketwave.dto.response.BookingItemResponse;
import com.ticketwave.dto.response.BookingResponse;
import com.ticketwave.entity.*;
import com.ticketwave.enums.BookingStatus;
import com.ticketwave.enums.SeatStatus;
import com.ticketwave.exception.BookingConflictException;
import com.ticketwave.exception.ResourceNotFoundException;
import com.ticketwave.exception.UnauthorizedOperationException;
import com.ticketwave.repository.*;
import com.ticketwave.util.PnrGenerator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class BookingService {

    private static final Logger log = LoggerFactory.getLogger(BookingService.class);

    private final BookingRepository bookingRepository;
    private final UserRepository userRepository;
    private final ScheduleRepository scheduleRepository;
    private final PassengerRepository passengerRepository;
    private final SeatService seatService;
    private final PnrGenerator pnrGenerator;

    public BookingService(BookingRepository bookingRepository,
                          UserRepository userRepository,
                          ScheduleRepository scheduleRepository,
                          PassengerRepository passengerRepository,
                          SeatService seatService,
                          PnrGenerator pnrGenerator) {
        this.bookingRepository = bookingRepository;
        this.userRepository = userRepository;
        this.scheduleRepository = scheduleRepository;
        this.passengerRepository = passengerRepository;
        this.seatService = seatService;
        this.pnrGenerator = pnrGenerator;
    }

    @Transactional
    public BookingResponse createBooking(String username, BookingRequest request) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));

        Schedule schedule = scheduleRepository.findById(request.getScheduleId())
                .orElseThrow(() -> new ResourceNotFoundException("Schedule not found: " + request.getScheduleId()));

        String pnr = pnrGenerator.generate();

        Booking booking = Booking.builder()
                .user(user)
                .schedule(schedule)
                .pnr(pnr)
                .status(BookingStatus.INITIATED)
                .totalAmount(BigDecimal.ZERO)
                .items(new ArrayList<>())
                .payments(new ArrayList<>())
                .build();

        Booking savedBooking = bookingRepository.save(booking);

        BigDecimal total = BigDecimal.ZERO;
        List<BookingItem> items = new ArrayList<>();

        for (BookingItemRequest itemReq : request.getItems()) {
            Seat seat = seatService.holdSeat(itemReq.getSeatId());

            Passenger passenger = passengerRepository.findById(itemReq.getPassengerId())
                    .orElseThrow(() -> new ResourceNotFoundException("Passenger not found: " + itemReq.getPassengerId()));

            BigDecimal modifier = seat.getPriceModifier() != null ? seat.getPriceModifier() : BigDecimal.ONE;
            BigDecimal fare = schedule.getBaseFare().multiply(modifier);

            BookingItem item = BookingItem.builder()
                    .booking(savedBooking)
                    .seat(seat)
                    .passenger(passenger)
                    .fare(fare)
                    .build();

            items.add(item);
            total = total.add(fare);
        }

        savedBooking.setItems(items);
        savedBooking.setTotalAmount(total);
        bookingRepository.save(savedBooking);

        log.info("Created booking PNR {} for user {}", pnr, username);
        return toResponse(savedBooking);
    }

    @Transactional
    public BookingResponse confirmBooking(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + bookingId));

        if (booking.getStatus() != BookingStatus.INITIATED) {
            throw new BookingConflictException("Booking is not in INITIATED state: " + bookingId);
        }

        booking.getItems().forEach(item -> seatService.confirmSeat(item.getSeat()));
        booking.setStatus(BookingStatus.CONFIRMED);
        bookingRepository.save(booking);
        log.info("Confirmed booking PNR {}", booking.getPnr());
        return toResponse(booking);
    }

    @Transactional
    public BookingResponse cancelBooking(Long bookingId, String username) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + bookingId));

        if (!booking.getUser().getUsername().equals(username)) {
            throw new UnauthorizedOperationException("You do not own this booking");
        }
        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new BookingConflictException("Booking is already cancelled");
        }

        booking.getItems().forEach(item -> {
            if (item.getSeat().getStatus() != SeatStatus.AVAILABLE) {
                seatService.releaseSeat(item.getSeat());
            }
        });
        booking.setStatus(BookingStatus.CANCELLED);
        bookingRepository.save(booking);
        log.info("Cancelled booking PNR {}", booking.getPnr());
        return toResponse(booking);
    }

    public BookingResponse getById(Long bookingId) {
        Booking booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + bookingId));
        return toResponse(booking);
    }

    public List<BookingResponse> getByUser(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
        return bookingRepository.findByUser(user).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public BookingResponse toResponse(Booking b) {
        List<BookingItemResponse> itemResponses = b.getItems().stream()
                .map(item -> BookingItemResponse.builder()
                        .itemId(item.getItemId())
                        .seatNumber(item.getSeat().getSeatNumber())
                        .seatClass(item.getSeat().getSeatClass())
                        .passengerName(item.getPassenger().getFullName())
                        .fare(item.getFare())
                        .build())
                .collect(Collectors.toList());

        return BookingResponse.builder()
                .bookingId(b.getBookingId())
                .pnr(b.getPnr())
                .username(b.getUser().getUsername())
                .scheduleId(b.getSchedule().getScheduleId())
                .origin(b.getSchedule().getRoute().getOrigin())
                .destination(b.getSchedule().getRoute().getDestination())
                .departureTime(b.getSchedule().getDepartureTime())
                .status(b.getStatus())
                .totalAmount(b.getTotalAmount())
                .bookingTime(b.getBookingTime())
                .items(itemResponses)
                .build();
    }
}
