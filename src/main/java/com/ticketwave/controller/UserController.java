package com.ticketwave.controller;

import com.ticketwave.dto.response.UserResponse;
import com.ticketwave.entity.Passenger;
import com.ticketwave.service.PassengerService;
import com.ticketwave.service.UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private static final Logger log = LoggerFactory.getLogger(UserController.class);

    private final UserService userService;
    private final PassengerService passengerService;

    public UserController(UserService userService, PassengerService passengerService) {
        this.userService = userService;
        this.passengerService = passengerService;
    }

    @GetMapping("/me")
    public ResponseEntity<UserResponse> getMyProfile(Principal principal) {
        return ResponseEntity.ok(userService.getByUsername(principal.getName()));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(userService.getById(id));
    }

    @GetMapping("/me/passengers")
    public ResponseEntity<List<Passenger>> getMyPassengers(Principal principal) {
        return ResponseEntity.ok(passengerService.getByUser(principal.getName()));
    }

    @PostMapping("/me/passengers")
    public ResponseEntity<Passenger> addPassenger(@RequestBody Passenger passenger, Principal principal) {
        log.info("Adding passenger for user {}", principal.getName());
        return ResponseEntity.status(201).body(passengerService.create(principal.getName(), passenger));
    }

    @DeleteMapping("/me/passengers/{passengerId}")
    public ResponseEntity<Void> deletePassenger(@PathVariable Long passengerId) {
        passengerService.delete(passengerId);
        return ResponseEntity.noContent().build();
    }
}
