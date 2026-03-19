package com.ticketwave.util;

import com.ticketwave.repository.BookingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PnrGeneratorTest {

    @Mock
    private BookingRepository bookingRepository;

    private PnrGenerator pnrGenerator;

    @BeforeEach
    void setUp() {
        pnrGenerator = new PnrGenerator(bookingRepository);
    }

    @Test
    void generate_shouldReturnSixCharUppercasePnr_whenUniqueOnFirstTry() {
        when(bookingRepository.existsByPnr(org.mockito.ArgumentMatchers.anyString())).thenReturn(false);

        String pnr = pnrGenerator.generate();

        assertThat(pnr).hasSize(6);
        assertThat(pnr).matches("^[A-Z0-9]{6}$");
    }

    @Test
    void generate_shouldRetryWhenCollisionOccurs_thenSucceed() {
        when(bookingRepository.existsByPnr(org.mockito.ArgumentMatchers.anyString()))
                .thenReturn(true)
                .thenReturn(false);

        String pnr = pnrGenerator.generate();

        assertThat(pnr).hasSize(6);
        assertThat(pnr).matches("^[A-Z0-9]{6}$");
        org.mockito.Mockito.verify(bookingRepository, times(2))
                .existsByPnr(org.mockito.ArgumentMatchers.anyString());
    }

    @Test
    void generate_shouldThrowAfterMoreThanHundredAttempts_whenAlwaysColliding() {
        when(bookingRepository.existsByPnr(org.mockito.ArgumentMatchers.anyString())).thenReturn(true);

        assertThatThrownBy(() -> pnrGenerator.generate())
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Unable to generate unique PNR after 100 attempts");
    }
}