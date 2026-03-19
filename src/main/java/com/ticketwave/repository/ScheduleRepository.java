package com.ticketwave.repository;

import com.ticketwave.entity.Schedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ScheduleRepository extends JpaRepository<Schedule, Long> {

    @Query("SELECT s FROM Schedule s JOIN s.route r " +
           "WHERE (:origin IS NULL OR LOWER(r.origin) LIKE LOWER(CONCAT('%', :origin, '%'))) " +
           "AND (:destination IS NULL OR LOWER(r.destination) LIKE LOWER(CONCAT('%', :destination, '%'))) " +
           "AND (:from IS NULL OR s.departureTime >= :from) " +
           "AND (:to IS NULL OR s.departureTime <= :to) " +
           "AND (:type IS NULL OR CAST(r.type AS string) = :type)")
    List<Schedule> searchSchedules(@Param("origin") String origin,
                                   @Param("destination") String destination,
                                   @Param("from") LocalDateTime from,
                                   @Param("to") LocalDateTime to,
                                   @Param("type") String type);
}
