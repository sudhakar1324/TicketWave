package com.ticketwave.entity;

import com.ticketwave.enums.RouteType;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "routes")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Route {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "route_id")
    private Long routeId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "operator_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private User operator;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false)
    private RouteType type;

    @NotBlank
    @Column(name = "origin", nullable = false)
    private String origin;

    @Column(name = "destination")
    private String destination;

    @Column(name = "venue")
    private String venue;

    @Column(name = "duration")
    private String duration;

    @OneToMany(mappedBy = "route", cascade = CascadeType.ALL, orphanRemoval = true)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    @Builder.Default
    private List<Schedule> schedules = new ArrayList<>();
}
