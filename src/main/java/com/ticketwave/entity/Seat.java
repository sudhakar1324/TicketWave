package com.ticketwave.entity;

import com.ticketwave.enums.SeatStatus;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "seats")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Seat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "seat_id")
    private Long seatId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "schedule_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Schedule schedule;

    @NotBlank
    @Column(name = "seat_number", nullable = false)
    private String seatNumber;

    @Column(name = "seat_class")
    private String seatClass;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private SeatStatus status;

    @Column(name = "price_modifier")
    private BigDecimal priceModifier;

    @Column(name = "held_until")
    private LocalDateTime heldUntil;
}
