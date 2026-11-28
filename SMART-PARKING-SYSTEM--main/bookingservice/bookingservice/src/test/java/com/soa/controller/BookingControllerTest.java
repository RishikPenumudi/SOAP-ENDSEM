package com.soa.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import com.soa.entity.ParkingBooking;
import com.soa.service.BookingService;

@WebMvcTest(BookingController.class)
class BookingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BookingService bookingService;

    @Test
    void createBooking_valid_returnsCreated() throws Exception {
        ParkingBooking saved = new ParkingBooking();
        saved.setId(1L);
        saved.setSlotId(1L);
        saved.setVehicleNumber("AP16AB1234");
        saved.setOwnerName("Test User");
        saved.setStatus("BOOKED");

        when(bookingService.createBooking(any(ParkingBooking.class))).thenReturn(saved);

        mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"slotId\":1,\"vehicleNumber\":\"AP16AB1234\",\"ownerName\":\"Test User\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("BOOKED"));
    }

    @Test
    void getAllBookings_returnsOk() throws Exception {
        ParkingBooking booking = new ParkingBooking();
        booking.setId(1L);
        booking.setSlotId(1L);
        booking.setStatus("BOOKED");

        when(bookingService.getAllBookings()).thenReturn(List.of(booking));

        mockMvc.perform(get("/api/bookings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1));
    }

    @Test
    void getBookingById_missing_returnsNotFound() throws Exception {
        when(bookingService.getBookingById(99L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found"));

        mockMvc.perform(get("/api/bookings/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void cancelBooking_valid_returnsCancelled() throws Exception {
        ParkingBooking cancelled = new ParkingBooking();
        cancelled.setId(1L);
        cancelled.setSlotId(1L);
        cancelled.setStatus("CANCELLED");

        when(bookingService.cancelBooking(1L)).thenReturn(cancelled);

        mockMvc.perform(patch("/api/bookings/1/cancel"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }
}
