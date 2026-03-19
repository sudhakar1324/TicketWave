package com.ticketwave.util;

import com.ticketwave.repository.BookingRepository;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class PnrGenerator {

    private final BookingRepository bookingRepository;

    public PnrGenerator(BookingRepository bookingRepository) {
        this.bookingRepository = bookingRepository;
    }

    public String generate() {
        String pnr;
        int attempts = 0;
        do {
            pnr = UUID.randomUUID().toString().replace("-", "").toUpperCase().substring(0, 6);
            attempts++;
            if (attempts > 100) {
                throw new IllegalStateException("Unable to generate unique PNR after 100 attempts");
            }
        } while (bookingRepository.existsByPnr(pnr));
        return pnr;
    }
}
