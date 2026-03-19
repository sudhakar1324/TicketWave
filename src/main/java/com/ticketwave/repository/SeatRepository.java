package com.ticketwave.repository;

import com.ticketwave.entity.Schedule;
import com.ticketwave.entity.Seat;
import com.ticketwave.enums.SeatStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface SeatRepository extends JpaRepository<Seat, Long> {
    List<Seat> findByScheduleAndStatus(Schedule schedule, SeatStatus status);
    List<Seat> findByStatusAndHeldUntilBefore(SeatStatus status, LocalDateTime time);
    List<Seat> findBySchedule(Schedule schedule);
}
