package com.ticketwave.repository;

import com.ticketwave.entity.Passenger;
import com.ticketwave.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PassengerRepository extends JpaRepository<Passenger, Long> {
    List<Passenger> findByUser(User user);
}
