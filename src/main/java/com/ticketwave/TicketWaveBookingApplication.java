package com.ticketwave;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class TicketWaveBookingApplication {
    public static void main(String[] args) {
        SpringApplication.run(TicketWaveBookingApplication.class, args);
    }
}
