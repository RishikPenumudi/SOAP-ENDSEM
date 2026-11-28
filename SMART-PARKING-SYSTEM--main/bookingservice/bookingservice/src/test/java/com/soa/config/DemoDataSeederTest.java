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

import com.soa.client.SlotServiceClient;
import com.soa.repository.BookingRepository;

@ExtendWith(MockitoExtension.class)
class DemoDataSeederTest {

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private SlotServiceClient slotServiceClient;

    @InjectMocks
    private DemoDataSeeder demoDataSeeder;

    @Test
    void seedFromSlots_emptyDatabase_seedsBookingsForMatchingSlots() {
        when(bookingRepository.count()).thenReturn(0L);
        demoDataSeeder.seedFromSlots(List.of(
                Map.of("id", 1L, "slotNumber", "A-101"),
                Map.of("id", 2L, "slotNumber", "A-102")));

        verify(bookingRepository).saveAll(anyList());
    }

    @Test
    void seedFromSlots_existingData_skipsSeeding() {
        when(bookingRepository.count()).thenReturn(2L);
        demoDataSeeder.seedFromSlots(List.of(Map.of("id", 2L, "slotNumber", "A-102")));
        verify(bookingRepository, never()).saveAll(anyList());
    }
}
