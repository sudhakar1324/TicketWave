package com.ticketwave.repository;

import com.ticketwave.entity.Payment;
import com.ticketwave.entity.Refund;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RefundRepository extends JpaRepository<Refund, Long> {
    List<Refund> findByPayment(Payment payment);
}
