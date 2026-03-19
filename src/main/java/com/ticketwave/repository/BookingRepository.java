package com.ticketwave.repository;

import com.ticketwave.entity.Booking;
import com.ticketwave.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {
    Optional<Booking> findByPnr(String pnr);
    boolean existsByPnr(String pnr);
    List<Booking> findByUser(User user);
}
