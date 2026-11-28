package com.soa.config;

import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.soa.repository.ParkingSlotRepository;

@ExtendWith(MockitoExtension.class)
class DemoDataSeederTest {

    @Mock
    private ParkingSlotRepository parkingSlotRepository;

    @InjectMocks
    private DemoDataSeeder demoDataSeeder;

    @Test
    void run_emptyDatabase_seedsDemoSlots() {
        when(parkingSlotRepository.count()).thenReturn(0L);
        demoDataSeeder.run();
        verify(parkingSlotRepository).saveAll(anyList());
    }

    @Test
    void run_existingData_skipsSeeding() {
        when(parkingSlotRepository.count()).thenReturn(3L);
        demoDataSeeder.run();
        verify(parkingSlotRepository, never()).saveAll(anyList());
    }
}
