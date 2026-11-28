package com.soa.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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

import com.soa.entity.ParkingSlot;
import com.soa.service.ParkingSlotService;

@WebMvcTest(ParkingSlotController.class)
class ParkingSlotControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ParkingSlotService parkingSlotService;

    @Test
    void getAllSlots_returnsOk() throws Exception {
        ParkingSlot slot = new ParkingSlot();
        slot.setId(1L);
        slot.setSlotNumber("A-101");
        slot.setVehicleType("CAR");
        slot.setAvailable(true);

        when(parkingSlotService.getAllSlots()).thenReturn(List.of(slot));

        mockMvc.perform(get("/api/slots"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].slotNumber").value("A-101"))
                .andExpect(jsonPath("$[0].available").value(true));
    }

    @Test
    void getSlotById_missing_returnsNotFound() throws Exception {
        when(parkingSlotService.getSlotById(999L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Parking slot not found"));

        mockMvc.perform(get("/api/slots/999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void createSlot_valid_returnsCreated() throws Exception {
        ParkingSlot saved = new ParkingSlot();
        saved.setId(1L);
        saved.setSlotNumber("A-101");
        saved.setVehicleType("CAR");
        saved.setAvailable(true);

        when(parkingSlotService.createSlot(any(ParkingSlot.class))).thenReturn(saved);

        mockMvc.perform(post("/api/slots")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"slotNumber\":\"A-101\",\"vehicleType\":\"CAR\",\"available\":true}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.slotNumber").value("A-101"));
    }

    @Test
    void createSlot_invalid_returnsBadRequest() throws Exception {
        when(parkingSlotService.createSlot(any(ParkingSlot.class)))
                .thenThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST, "Slot number is required"));

        mockMvc.perform(post("/api/slots")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"slotNumber\":\"\",\"vehicleType\":\"CAR\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateAvailability_conflict_returnsConflict() throws Exception {
        when(parkingSlotService.updateAvailability(eq(1L), eq(false)))
                .thenThrow(new ResponseStatusException(HttpStatus.CONFLICT, "Parking slot is already unavailable"));

        mockMvc.perform(patch("/api/slots/1/availability").param("available", "false"))
                .andExpect(status().isConflict());
    }
}
