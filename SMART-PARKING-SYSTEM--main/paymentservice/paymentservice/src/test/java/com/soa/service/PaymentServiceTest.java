package com.soa.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.nio.charset.StandardCharsets;
import java.util.List;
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

import com.soa.client.BookingServiceClient;
import com.soa.entity.ParkingPayment;
import com.soa.repository.PaymentRepository;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;

    @Mock
    private BookingServiceClient bookingServiceClient;

    @InjectMocks
    private PaymentService paymentService;

    @Test
    void createPayment_activeBooking_returnsSuccessPayment() {
        ParkingPayment input = new ParkingPayment();
        input.setBookingId(3L);
        input.setAmount(100.0);
        input.setPaymentMethod("UPI");

        when(bookingServiceClient.getBooking(3L)).thenReturn(Map.of("id", 3L, "status", "BOOKED"));
        when(paymentRepository.save(any(ParkingPayment.class))).thenAnswer(inv -> {
            ParkingPayment p = inv.getArgument(0);
            p.setId(5L);
            return p;
        });

        ParkingPayment result = paymentService.createPayment(input);

        assertEquals(5L, result.getId());
        assertEquals("SUCCESS", result.getStatus());
        assertEquals("UPI", result.getPaymentMethod());
    }

    @Test
    void createPayment_invalidAmount_throwsBadRequest() {
        ParkingPayment input = new ParkingPayment();
        input.setBookingId(3L);
        input.setAmount(-50.0);
        input.setPaymentMethod("UPI");

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.createPayment(input));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(bookingServiceClient, never()).getBooking(any());
    }

    @Test
    void createPayment_cancelledBooking_throwsConflict() {
        ParkingPayment input = new ParkingPayment();
        input.setBookingId(3L);
        input.setAmount(100.0);
        input.setPaymentMethod("UPI");

        when(bookingServiceClient.getBooking(3L)).thenReturn(Map.of("id", 3L, "status", "CANCELLED"));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.createPayment(input));

        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void createPayment_missingBooking_throwsNotFound() {
        ParkingPayment input = new ParkingPayment();
        input.setBookingId(999L);
        input.setAmount(100.0);
        input.setPaymentMethod("UPI");

        when(bookingServiceClient.getBooking(999L)).thenThrow(
                HttpClientErrorException.create(
                        HttpStatus.NOT_FOUND, "Not Found", HttpHeaders.EMPTY, new byte[0], StandardCharsets.UTF_8));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.createPayment(input));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void createPayment_bookingServiceUnavailable_throwsServiceUnavailable() {
        ParkingPayment input = new ParkingPayment();
        input.setBookingId(3L);
        input.setAmount(100.0);
        input.setPaymentMethod("UPI");

        when(bookingServiceClient.getBooking(3L))
                .thenThrow(new ResourceAccessException("Booking Service unreachable"));

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.createPayment(input));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, ex.getStatusCode());
    }

    @Test
    void getPaymentById_missing_throwsNotFound() {
        when(paymentRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.getPaymentById(99L));

        assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    }

    @Test
    void getPaymentsByBookingId_returnsMatchingPayments() {
        ParkingPayment p = new ParkingPayment();
        p.setId(1L);
        p.setBookingId(3L);
        when(paymentRepository.findByBookingId(3L)).thenReturn(List.of(p));

        List<ParkingPayment> list = paymentService.getPaymentsByBookingId(3L);
        assertEquals(1, list.size());
    }

    @Test
    void createPayment_blankPaymentMethod_throwsBadRequest() {
        ParkingPayment input = new ParkingPayment();
        input.setBookingId(3L);
        input.setAmount(100.0);
        input.setPaymentMethod(" ");

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> paymentService.createPayment(input));

        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        verify(bookingServiceClient, never()).getBooking(any());
    }
}
