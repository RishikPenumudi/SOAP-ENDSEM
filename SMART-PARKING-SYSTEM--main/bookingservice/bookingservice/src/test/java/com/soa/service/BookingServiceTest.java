package com.soa.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.server.ResponseStatusException;

import com.soa.client.SlotServiceClient;
import com.soa.entity.ParkingBooking;
import com.soa.repository.BookingRepository;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private SlotServiceClient slotServiceClient;

    @InjectMocks
    private BookingService bookingService;

    @Test
    void createBooking_availableSlot_reservesSlotAndSavesBooking() {
        ParkingBooking input = new ParkingBooking();
        input.setSlotId(1L);
        input.setVehicleNumber("AP16AB1234");
        input.setOwnerName("Test User");

        when(slotServiceClient.getSlot(1L)).thenReturn(Map.of("id", 1L, "available", true));
        when(bookingRepository.save(any(ParkingBooking.class))).thenAnswer(inv -> {
            ParkingBooking b = inv.getArgument(0);
            b.setId(10L);
            return b;
        });
        when(slotServiceClient.updateAvailability(1L, false)).thenReturn(Map.of("id", 1L, "available", false));

        ParkingBooking result = bookingService.createBooking(input);

        assertEquals(10L, result.getId());
        assertEquals("BOOKED", result.getStatus());
        verify(slotServiceClient).updateAvailability(1L, false);
    }

    @Test
    void createBooking_occupiedSlot_throwsConflict() {
        ParkingBooking input = new ParkingBooking();
        input.setSlotId(1L);
        input.setVehicleNumber("AP16AB1234");
        input.setOwnerName("Test User");

        when(slotServiceClient.getSlot(1L)).thenReturn(Map.of("id", 1L, "available", false));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> bookingService.createBooking(input));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void createBooking_missingSlot_throwsNotFound() {
        ParkingBooking input = new ParkingBooking();
        input.setSlotId(999L);
        input.setVehicleNumber("AP16AB1234");
        input.setOwnerName("Test User");

        when(slotServiceClient.getSlot(999L)).thenThrow(
                HttpClientErrorException.create(
                        HttpStatus.NOT_FOUND, "Not Found", HttpHeaders.EMPTY, new byte[0], StandardCharsets.UTF_8));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> bookingService.createBooking(input));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void createBooking_slotReserveFails_rollsBackSavedBooking() {
        ParkingBooking input = new ParkingBooking();
        input.setSlotId(1L);
        input.setVehicleNumber("AP16AB1234");
        input.setOwnerName("Test User");

        when(slotServiceClient.getSlot(1L)).thenReturn(Map.of("id", 1L, "available", true));
        when(bookingRepository.save(any(ParkingBooking.class))).thenAnswer(inv -> {
            ParkingBooking b = inv.getArgument(0);
            b.setId(10L);
            return b;
        });
        when(slotServiceClient.updateAvailability(1L, false))
                .thenThrow(new ResourceAccessException("Connection refused"));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> bookingService.createBooking(input));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, ex.getStatusCode());
        verify(bookingRepository).delete(any(ParkingBooking.class));
    }

    @Test
    void cancelBooking_validBooking_restoresSlotAndUpdatesStatus() {
        ParkingBooking existing = new ParkingBooking();
        existing.setId(10L);
        existing.setSlotId(1L);
        existing.setStatus("BOOKED");

        when(bookingRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(slotServiceClient.updateAvailability(1L, true)).thenReturn(Map.of("id", 1L, "available", true));
        when(bookingRepository.save(any(ParkingBooking.class))).thenAnswer(inv -> inv.getArgument(0));

        ParkingBooking cancelled = bookingService.cancelBooking(10L);

        assertEquals("CANCELLED", cancelled.getStatus());
        verify(slotServiceClient).updateAvailability(1L, true);
    }

    @Test
    void cancelBooking_alreadyCancelled_throwsConflict() {
        ParkingBooking existing = new ParkingBooking();
        existing.setId(10L);
        existing.setSlotId(1L);
        existing.setStatus("CANCELLED");

        when(bookingRepository.findById(10L)).thenReturn(Optional.of(existing));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> bookingService.cancelBooking(10L));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(slotServiceClient, never()).updateAvailability(any(), anyBoolean());
    }

    @Test
    void cancelBooking_slotServiceUnavailable_doesNotUpdateBookingStatus() {
        ParkingBooking existing = new ParkingBooking();
        existing.setId(10L);
        existing.setSlotId(1L);
        existing.setStatus("BOOKED");

        when(bookingRepository.findById(10L)).thenReturn(Optional.of(existing));
        when(slotServiceClient.updateAvailability(1L, true))
                .thenThrow(new ResourceAccessException("Slot Service down"));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> bookingService.cancelBooking(10L));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, ex.getStatusCode());
        assertEquals("BOOKED", existing.getStatus());
        verify(bookingRepository, never()).save(any());
    }

    @Test
    void createBooking_blankVehicleNumber_throwsBadRequest() {
        ParkingBooking input = new ParkingBooking();
        input.setSlotId(1L);
        input.setVehicleNumber("   ");
        input.setOwnerName("Test User");

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> bookingService.createBooking(input));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(slotServiceClient, never()).getSlot(any());
    }

    @Test
    void getBookingById_missing_throwsNotFound() {
        when(bookingRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> bookingService.getBookingById(99L));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }
}
