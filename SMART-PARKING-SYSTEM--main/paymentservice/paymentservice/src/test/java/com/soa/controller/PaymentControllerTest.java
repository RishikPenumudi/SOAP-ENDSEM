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

import com.soa.entity.ParkingPayment;
import com.soa.service.PaymentService;

@WebMvcTest(PaymentController.class)
class PaymentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PaymentService paymentService;

    @Test
    void createPayment_valid_returnsCreated() throws Exception {
        ParkingPayment saved = new ParkingPayment();
        saved.setId(1L);
        saved.setBookingId(3L);
        saved.setAmount(100.0);
        saved.setPaymentMethod("UPI");
        saved.setStatus("SUCCESS");

        when(paymentService.createPayment(any(ParkingPayment.class))).thenReturn(saved);

        mockMvc.perform(post("/api/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookingId\":3,\"amount\":100,\"paymentMethod\":\"UPI\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.status").value("SUCCESS"));
    }

    @Test
    void createPayment_invalidAmount_returnsBadRequest() throws Exception {
        when(paymentService.createPayment(any(ParkingPayment.class)))
                .thenThrow(new ResponseStatusException(HttpStatus.BAD_REQUEST, "Amount must be positive"));

        mockMvc.perform(post("/api/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookingId\":3,\"amount\":0,\"paymentMethod\":\"UPI\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getPaymentsByBookingId_returnsOk() throws Exception {
        ParkingPayment p = new ParkingPayment();
        p.setId(1L);
        p.setBookingId(3L);
        p.setAmount(100.0);
        p.setStatus("SUCCESS");

        when(paymentService.getPaymentsByBookingId(3L)).thenReturn(List.of(p));

        mockMvc.perform(get("/api/payments/booking/3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].bookingId").value(3));
    }
}
