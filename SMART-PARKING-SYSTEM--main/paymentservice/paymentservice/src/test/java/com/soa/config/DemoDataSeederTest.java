package com.soa.config;

import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.soa.client.BookingServiceClient;
import com.soa.repository.PaymentRepository;

@ExtendWith(MockitoExtension.class)
class DemoDataSeederTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private BookingServiceClient bookingServiceClient;

    @InjectMocks
    private DemoDataSeeder demoDataSeeder;

    @Test
    void seedFromBookings_emptyDatabase_seedsSimulatedPayments() {
        when(paymentRepository.count()).thenReturn(0L);
        demoDataSeeder.seedFromBookings(List.of(
                Map.of("id", 10L, "status", "BOOKED"),
                Map.of("id", 11L, "status", "CANCELLED")));

        verify(paymentRepository).saveAll(anyList());
    }

    @Test
    void seedFromBookings_existingData_skipsSeeding() {
        when(paymentRepository.count()).thenReturn(1L);
        demoDataSeeder.seedFromBookings(List.of(Map.of("id", 10L, "status", "BOOKED")));
        verify(paymentRepository, never()).saveAll(anyList());
    }
}
