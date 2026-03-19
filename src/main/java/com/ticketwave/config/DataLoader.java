package com.ticketwave.config;

import com.ticketwave.entity.*;
import com.ticketwave.enums.BookingStatus;
import com.ticketwave.enums.PaymentMethod;
import com.ticketwave.enums.PaymentStatus;
import com.ticketwave.enums.Role;
import com.ticketwave.enums.RouteType;
import com.ticketwave.enums.SeatStatus;
import com.ticketwave.repository.*;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Component
public class DataLoader {

    private static final Logger log = LoggerFactory.getLogger(DataLoader.class);

    private final UserRepository userRepository;
    private final RouteRepository routeRepository;
    private final ScheduleRepository scheduleRepository;
    private final SeatRepository seatRepository;
        private final PassengerRepository passengerRepository;
        private final BookingRepository bookingRepository;
        private final BookingItemRepository bookingItemRepository;
        private final PaymentRepository paymentRepository;
        private final RefundRepository refundRepository;
        private final AuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;

    public DataLoader(UserRepository userRepository,
                      RouteRepository routeRepository,
                      ScheduleRepository scheduleRepository,
                      SeatRepository seatRepository,
                                          PassengerRepository passengerRepository,
                                          BookingRepository bookingRepository,
                                          BookingItemRepository bookingItemRepository,
                                          PaymentRepository paymentRepository,
                                          RefundRepository refundRepository,
                                          AuditLogRepository auditLogRepository,
                      PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.routeRepository = routeRepository;
        this.scheduleRepository = scheduleRepository;
        this.seatRepository = seatRepository;
                this.passengerRepository = passengerRepository;
                this.bookingRepository = bookingRepository;
                this.bookingItemRepository = bookingItemRepository;
                this.paymentRepository = paymentRepository;
                this.refundRepository = refundRepository;
                this.auditLogRepository = auditLogRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @PostConstruct
    public void loadData() {
                if (userRepository.count() > 0) {
                        log.info("Master data already seeded, skipping base seed");
                } else {
                        log.info("Seeding initial master data...");
                        seedMasterData();
                }

                if (bookingRepository.count() > 0) {
                        log.info("Booking sample data already seeded, skipping booking seed");
                        return;
                }

                seedBookingData();
        }

        private void seedMasterData() {

        // --- Users ---
        User admin = User.builder()
                .username("admin")
                .passwordHash(passwordEncoder.encode("admin123"))
                .email("admin@ticketwave.com")
                .role(Role.ADMIN)
                .build();

        User operator = User.builder()
                .username("operator1")
                .passwordHash(passwordEncoder.encode("operator123"))
                .email("operator1@ticketwave.com")
                .role(Role.OPERATOR)
                .build();

        User customer1 = User.builder()
                .username("customer1")
                .passwordHash(passwordEncoder.encode("customer123"))
                .email("customer1@ticketwave.com")
                .role(Role.CUSTOMER)
                .build();

        User customer2 = User.builder()
                .username("customer2")
                .passwordHash(passwordEncoder.encode("customer123"))
                .email("customer2@ticketwave.com")
                .role(Role.CUSTOMER)
                .build();

        User support = User.builder()
                .username("support1")
                .passwordHash(passwordEncoder.encode("support123"))
                .email("support1@ticketwave.com")
                .role(Role.SUPPORT)
                .build();

        userRepository.save(admin);
        userRepository.save(operator);
        userRepository.save(customer1);
        userRepository.save(customer2);
        userRepository.save(support);

        // --- Routes ---
        Route flightRoute = Route.builder()
                .operator(operator)
                .type(RouteType.FLIGHT)
                .origin("Delhi")
                .destination("Mumbai")
                .venue("Indira Gandhi International Airport")
                .duration("2h 15m")
                .build();

        Route busRoute = Route.builder()
                .operator(operator)
                .type(RouteType.BUS)
                .origin("Bangalore")
                .destination("Chennai")
                .venue("Majestic Bus Terminal")
                .duration("6h 00m")
                .build();

        routeRepository.save(flightRoute);
        routeRepository.save(busRoute);

        // --- Schedules ---
        Schedule flightSchedule = Schedule.builder()
                .route(flightRoute)
                .departureTime(LocalDateTime.now().plusDays(3).withHour(8).withMinute(0))
                .arrivalTime(LocalDateTime.now().plusDays(3).withHour(10).withMinute(15))
                .baseFare(new BigDecimal("4500.00"))
                .currency("INR")
                .status("ACTIVE")
                .build();

        Schedule busSchedule = Schedule.builder()
                .route(busRoute)
                .departureTime(LocalDateTime.now().plusDays(2).withHour(22).withMinute(0))
                .arrivalTime(LocalDateTime.now().plusDays(3).withHour(4).withMinute(0))
                .baseFare(new BigDecimal("750.00"))
                .currency("INR")
                .status("ACTIVE")
                .build();

        scheduleRepository.save(flightSchedule);
        scheduleRepository.save(busSchedule);

        // --- Seats for flight ---
        String[] flightSeatNums = {"1A", "1B", "1C", "2A", "2B", "2C", "3A", "3B", "3C", "3D"};
        for (int i = 0; i < flightSeatNums.length; i++) {
            String seatClass = i < 3 ? "BUSINESS" : "ECONOMY";
            BigDecimal modifier = i < 3 ? new BigDecimal("2.0") : BigDecimal.ONE;
            seatRepository.save(Seat.builder()
                    .schedule(flightSchedule)
                    .seatNumber(flightSeatNums[i])
                    .seatClass(seatClass)
                    .status(SeatStatus.AVAILABLE)
                    .priceModifier(modifier)
                    .build());
        }

        // --- Seats for bus ---
        for (int i = 1; i <= 10; i++) {
            seatRepository.save(Seat.builder()
                    .schedule(busSchedule)
                    .seatNumber("S" + i)
                    .seatClass("STANDARD")
                    .status(SeatStatus.AVAILABLE)
                    .priceModifier(BigDecimal.ONE)
                    .build());
        }

        log.info("Master data seeding completed: 5 users, 2 routes, 2 schedules, 20 seats");
    }

    private void seedBookingData() {
        log.info("Seeding sample booking data...");

        User admin = requireUser("admin");
        User customer1 = requireUser("customer1");
        User customer2 = requireUser("customer2");
        User support = requireUser("support1");

        List<Schedule> schedules = scheduleRepository.findAll();
        if (schedules.isEmpty()) {
            log.warn("No schedules found. Skipping booking data seeding.");
            return;
        }

        Schedule primarySchedule = schedules.get(0);
        Schedule secondarySchedule = schedules.size() > 1 ? schedules.get(1) : schedules.get(0);

        List<Seat> primarySeats = new ArrayList<>(seatRepository.findBySchedule(primarySchedule));
        List<Seat> secondarySeats = new ArrayList<>(seatRepository.findBySchedule(secondarySchedule));
        primarySeats.sort(Comparator.comparing(Seat::getSeatNumber));
        secondarySeats.sort(Comparator.comparing(Seat::getSeatNumber));

        if (primarySeats.size() < 4 || secondarySeats.size() < 3) {
            log.warn("Insufficient seats available to seed 5 bookings. Primary seats: {}, Secondary seats: {}",
                    primarySeats.size(), secondarySeats.size());
            return;
        }

        Seat pSeat1 = primarySeats.get(0);
        Seat pSeat2 = primarySeats.get(1);
        Seat pSeat3 = primarySeats.get(2);
        Seat pSeat4 = primarySeats.get(3);

        Seat sSeat1 = secondarySeats.get(0);
        Seat sSeat2 = secondarySeats.get(1);
        Seat sSeat3 = secondarySeats.get(2);

        Passenger c1Passenger1 = Passenger.builder()
                .user(customer1)
                .fullName("Aarav Mehta")
                .dob(LocalDate.of(1994, 5, 16))
                .idType("PASSPORT")
                .idNumber("P-C1-001")
                .build();

        Passenger c1Passenger2 = Passenger.builder()
                .user(customer1)
                .fullName("Isha Kapoor")
                .dob(LocalDate.of(1998, 11, 2))
                .idType("AADHAAR")
                .idNumber("A-C1-002")
                .build();

        Passenger c1Passenger3 = Passenger.builder()
                .user(customer1)
                .fullName("Rohan Shah")
                .dob(LocalDate.of(1991, 2, 21))
                .idType("AADHAAR")
                .idNumber("A-C1-003")
                .build();

        Passenger c2Passenger1 = Passenger.builder()
                .user(customer2)
                .fullName("Neha Verma")
                .dob(LocalDate.of(1996, 7, 8))
                .idType("PASSPORT")
                .idNumber("P-C2-001")
                .build();

        Passenger c2Passenger2 = Passenger.builder()
                .user(customer2)
                .fullName("Karan Nair")
                .dob(LocalDate.of(1989, 3, 27))
                .idType("AADHAAR")
                .idNumber("A-C2-002")
                .build();

        Passenger c2Passenger3 = Passenger.builder()
                .user(customer2)
                .fullName("Maya Iyer")
                .dob(LocalDate.of(1993, 9, 10))
                .idType("PASSPORT")
                .idNumber("P-C2-003")
                .build();

        passengerRepository.saveAll(List.of(
                c1Passenger1, c1Passenger2, c1Passenger3,
                c2Passenger1, c2Passenger2, c2Passenger3
        ));

        BigDecimal fareP1 = fareForSeat(primarySchedule, pSeat1);
        BigDecimal fareP2 = fareForSeat(primarySchedule, pSeat2);
        BigDecimal fareP3 = fareForSeat(primarySchedule, pSeat3);
        BigDecimal fareP4 = fareForSeat(primarySchedule, pSeat4);

        BigDecimal fareS1 = fareForSeat(secondarySchedule, sSeat1);
        BigDecimal fareS2 = fareForSeat(secondarySchedule, sSeat2);
        BigDecimal fareS3 = fareForSeat(secondarySchedule, sSeat3);

        Booking booking1 = bookingRepository.save(Booking.builder()
                .user(customer1)
                .schedule(primarySchedule)
                .pnr("TWB1001")
                .status(BookingStatus.CONFIRMED)
                .totalAmount(fareP1)
                .build());

        Booking booking2 = bookingRepository.save(Booking.builder()
                .user(customer1)
                .schedule(primarySchedule)
                .pnr("TWB1002")
                .status(BookingStatus.INITIATED)
                .totalAmount(fareP2)
                .build());

        Booking booking3 = bookingRepository.save(Booking.builder()
                .user(customer2)
                .schedule(secondarySchedule)
                .pnr("TWB1003")
                .status(BookingStatus.CANCELLED)
                .totalAmount(fareS1)
                .build());

        Booking booking4 = bookingRepository.save(Booking.builder()
                .user(customer2)
                .schedule(secondarySchedule)
                .pnr("TWB1004")
                .status(BookingStatus.CONFIRMED)
                .totalAmount(fareS2.add(fareS3))
                .build());

        Booking booking5 = bookingRepository.save(Booking.builder()
                .user(customer1)
                .schedule(primarySchedule)
                .pnr("TWB1005")
                .status(BookingStatus.CONFIRMED)
                .totalAmount(fareP3.add(fareP4))
                .build());

        List<BookingItem> bookingItems = List.of(
                BookingItem.builder().booking(booking1).seat(pSeat1).passenger(c1Passenger1).fare(fareP1).build(),
                BookingItem.builder().booking(booking2).seat(pSeat2).passenger(c1Passenger2).fare(fareP2).build(),
                BookingItem.builder().booking(booking3).seat(sSeat1).passenger(c2Passenger1).fare(fareS1).build(),
                BookingItem.builder().booking(booking4).seat(sSeat2).passenger(c2Passenger2).fare(fareS2).build(),
                BookingItem.builder().booking(booking4).seat(sSeat3).passenger(c2Passenger3).fare(fareS3).build(),
                BookingItem.builder().booking(booking5).seat(pSeat3).passenger(c1Passenger1).fare(fareP3).build(),
                BookingItem.builder().booking(booking5).seat(pSeat4).passenger(c1Passenger3).fare(fareP4).build()
        );
        bookingItemRepository.saveAll(bookingItems);

        Payment payment1 = Payment.builder()
                .booking(booking1)
                .amount(booking1.getTotalAmount())
                .method(PaymentMethod.CREDIT_CARD)
                .reference("PAY-TWB1001")
                .status(PaymentStatus.COMPLETED)
                .paidAt(LocalDateTime.now().minusDays(2))
                .build();

        Payment payment3 = Payment.builder()
                .booking(booking3)
                .amount(booking3.getTotalAmount())
                .method(PaymentMethod.UPI)
                .reference("PAY-TWB1003")
                .status(PaymentStatus.REFUNDED)
                .paidAt(LocalDateTime.now().minusDays(1))
                .build();

        Payment payment4 = Payment.builder()
                .booking(booking4)
                .amount(booking4.getTotalAmount())
                .method(PaymentMethod.DEBIT_CARD)
                .reference("PAY-TWB1004")
                .status(PaymentStatus.COMPLETED)
                .paidAt(LocalDateTime.now().minusHours(10))
                .build();

        Payment payment5 = Payment.builder()
                .booking(booking5)
                .amount(booking5.getTotalAmount())
                .method(PaymentMethod.NET_BANKING)
                .reference("PAY-TWB1005")
                .status(PaymentStatus.COMPLETED)
                .paidAt(LocalDateTime.now().minusHours(6))
                .build();

        paymentRepository.saveAll(List.of(payment1, payment3, payment4, payment5));

        Refund refund = Refund.builder()
                .payment(payment3)
                .amount(payment3.getAmount())
                .policyCode("CXL-STD")
                .processedBy(support)
                .processedAt(LocalDateTime.now().minusHours(12))
                .build();
        refundRepository.save(refund);

        pSeat1.setStatus(SeatStatus.BOOKED);
        pSeat1.setHeldUntil(null);

        pSeat2.setStatus(SeatStatus.HELD);
        pSeat2.setHeldUntil(LocalDateTime.now().plusMinutes(8));

        pSeat3.setStatus(SeatStatus.BOOKED);
        pSeat3.setHeldUntil(null);

        pSeat4.setStatus(SeatStatus.BOOKED);
        pSeat4.setHeldUntil(null);

        sSeat1.setStatus(SeatStatus.AVAILABLE);
        sSeat1.setHeldUntil(null);

        sSeat2.setStatus(SeatStatus.BOOKED);
        sSeat2.setHeldUntil(null);

        sSeat3.setStatus(SeatStatus.BOOKED);
        sSeat3.setHeldUntil(null);

        seatRepository.saveAll(List.of(pSeat1, pSeat2, pSeat3, pSeat4, sSeat1, sSeat2, sSeat3));

        auditLogRepository.saveAll(List.of(
                audit("BOOKING_CREATED", customer1.getUsername(), booking1, "Seeded confirmed booking"),
                audit("BOOKING_CREATED", customer1.getUsername(), booking2, "Seeded initiated booking"),
                audit("BOOKING_CREATED", customer2.getUsername(), booking3, "Seeded cancelled booking"),
                audit("BOOKING_CREATED", customer2.getUsername(), booking4, "Seeded confirmed multi-passenger booking"),
                audit("BOOKING_CREATED", customer1.getUsername(), booking5, "Seeded confirmed booking"),
                audit("REFUND_PROCESSED", admin.getUsername(), booking3, "Seeded refund processed by support")
        ));

        log.info("Booking data seeding completed: 5 bookings, {} booking items, 4 payments, 1 refund",
                bookingItems.size());
    }

    private User requireUser(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new IllegalStateException("Required seed user not found: " + username));
    }

    private BigDecimal fareForSeat(Schedule schedule, Seat seat) {
        BigDecimal modifier = seat.getPriceModifier() != null ? seat.getPriceModifier() : BigDecimal.ONE;
        return schedule.getBaseFare().multiply(modifier);
    }

    private AuditLog audit(String action, String performedBy, Booking booking, String details) {
        return AuditLog.builder()
                .action(action)
                .performedBy(performedBy)
                .targetEntity("Booking")
                .targetId(String.valueOf(booking.getBookingId()))
                .details(details + " [PNR=" + booking.getPnr() + "]")
                .build();
    }
}
