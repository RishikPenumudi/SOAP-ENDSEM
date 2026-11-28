package com.soa.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.soa.entity.ParkingSlot;
import com.soa.repository.ParkingSlotRepository;

@ExtendWith(MockitoExtension.class)
class ParkingSlotServiceTest {

    @Mock
    private ParkingSlotRepository parkingSlotRepository;

    @InjectMocks
    private ParkingSlotService parkingSlotService;

    @Test
    void createSlot_validInput_savesSlot() {
        ParkingSlot input = new ParkingSlot();
        input.setSlotNumber(" A-101 ");
        input.setVehicleType(" CAR ");
        input.setAvailable(true);

        when(parkingSlotRepository.existsBySlotNumberIgnoreCase("A-101")).thenReturn(false);
        when(parkingSlotRepository.save(any(ParkingSlot.class))).thenAnswer(inv -> {
            ParkingSlot saved = inv.getArgument(0);
            saved.setId(1L);
            return saved;
        });

        ParkingSlot result = parkingSlotService.createSlot(input);

        assertEquals(1L, result.getId());
        assertEquals("A-101", result.getSlotNumber());
        assertEquals("CAR", result.getVehicleType());
        assertTrue(result.isAvailable());
    }

    @Test
    void createSlot_blankSlotNumber_throwsBadRequest() {
        ParkingSlot input = new ParkingSlot();
        input.setSlotNumber("   ");
        input.setVehicleType("CAR");

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> parkingSlotService.createSlot(input));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(parkingSlotRepository, never()).save(any());
    }

    @Test
    void createSlot_duplicateSlotNumber_throwsConflict() {
        ParkingSlot input = new ParkingSlot();
        input.setSlotNumber("A-101");
        input.setVehicleType("CAR");

        when(parkingSlotRepository.existsBySlotNumberIgnoreCase("A-101")).thenReturn(true);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> parkingSlotService.createSlot(input));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(parkingSlotRepository, never()).save(any());
    }

    @Test
    void getSlotById_missingId_throwsNotFound() {
        when(parkingSlotRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> parkingSlotService.getSlotById(99L));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void getAllSlots_returnsAllSlots() {
        ParkingSlot s1 = new ParkingSlot();
        s1.setId(1L);
        s1.setSlotNumber("A-101");
        when(parkingSlotRepository.findAll()).thenReturn(List.of(s1));

        List<ParkingSlot> slots = parkingSlotService.getAllSlots();
        assertEquals(1, slots.size());
    }

    @Test
    void updateAvailability_markOccupiedSlotUnavailable_throwsConflict() {
        ParkingSlot existing = new ParkingSlot();
        existing.setId(1L);
        existing.setSlotNumber("A-101");
        existing.setVehicleType("CAR");
        existing.setAvailable(false);

        when(parkingSlotRepository.findById(1L)).thenReturn(Optional.of(existing));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> parkingSlotService.updateAvailability(1L, false));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(parkingSlotRepository, never()).save(any());
    }

    @Test
    void updateAvailability_toggleTrueFalseTrue_succeeds() {
        ParkingSlot existing = new ParkingSlot();
        existing.setId(1L);
        existing.setSlotNumber("A-101");
        existing.setVehicleType("CAR");
        existing.setAvailable(true);

        when(parkingSlotRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(parkingSlotRepository.save(any(ParkingSlot.class))).thenAnswer(inv -> inv.getArgument(0));

        ParkingSlot occupied = parkingSlotService.updateAvailability(1L, false);
        assertFalse(occupied.isAvailable());

        ParkingSlot freed = parkingSlotService.updateAvailability(1L, true);
        assertTrue(freed.isAvailable());
    }

    @Test
    void updateSlot_validInput_updatesFields() {
        ParkingSlot existing = new ParkingSlot();
        existing.setId(1L);
        existing.setSlotNumber("A-101");
        existing.setVehicleType("CAR");
        existing.setAvailable(true);

        ParkingSlot update = new ParkingSlot();
        update.setSlotNumber(" A-102 ");
        update.setVehicleType(" BIKE ");
        update.setAvailable(false);

        when(parkingSlotRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(parkingSlotRepository.existsBySlotNumberIgnoreCaseAndIdNot("A-102", 1L)).thenReturn(false);
        when(parkingSlotRepository.save(any(ParkingSlot.class))).thenAnswer(inv -> inv.getArgument(0));

        ParkingSlot result = parkingSlotService.updateSlot(1L, update);

        assertEquals("A-102", result.getSlotNumber());
        assertEquals("BIKE", result.getVehicleType());
        assertFalse(result.isAvailable());
    }

    @Test
    void deleteSlot_existingId_deletesSlot() {
        ParkingSlot existing = new ParkingSlot();
        existing.setId(1L);
        when(parkingSlotRepository.findById(1L)).thenReturn(Optional.of(existing));

        parkingSlotService.deleteSlot(1L);

        verify(parkingSlotRepository).delete(existing);
    }
}
