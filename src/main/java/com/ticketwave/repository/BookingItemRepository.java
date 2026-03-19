package com.ticketwave.repository;

import com.ticketwave.entity.Booking;
import com.ticketwave.entity.BookingItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BookingItemRepository extends JpaRepository<BookingItem, Long> {
    List<BookingItem> findByBooking(Booking booking);
}
