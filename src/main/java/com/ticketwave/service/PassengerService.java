package com.ticketwave.service;

import com.ticketwave.entity.Passenger;
import com.ticketwave.entity.User;
import com.ticketwave.exception.ResourceNotFoundException;
import com.ticketwave.repository.PassengerRepository;
import com.ticketwave.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PassengerService {

    private static final Logger log = LoggerFactory.getLogger(PassengerService.class);

    private final PassengerRepository passengerRepository;
    private final UserRepository userRepository;

    public PassengerService(PassengerRepository passengerRepository, UserRepository userRepository) {
        this.passengerRepository = passengerRepository;
        this.userRepository = userRepository;
    }

    public Passenger create(String username, Passenger passenger) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
        passenger.setUser(user);
        Passenger saved = passengerRepository.save(passenger);
        log.info("Created passenger {} for user {}", saved.getPassengerId(), username);
        return saved;
    }

    public List<Passenger> getByUser(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
        return passengerRepository.findByUser(user);
    }

    public Passenger getById(Long id) {
        return passengerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Passenger not found: " + id));
    }

    public void delete(Long id) {
        Passenger passenger = getById(id);
        passengerRepository.delete(passenger);
    }
}
