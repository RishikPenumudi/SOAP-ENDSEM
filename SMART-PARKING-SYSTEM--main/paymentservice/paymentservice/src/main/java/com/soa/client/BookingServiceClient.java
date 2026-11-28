package com.soa.client;

import java.util.List;
import java.util.Map;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class BookingServiceClient {

    private static final ParameterizedTypeReference<Map<String, Object>> MAP_TYPE =
            new ParameterizedTypeReference<>() {};
    private static final ParameterizedTypeReference<List<Map<String, Object>>> LIST_TYPE =
            new ParameterizedTypeReference<>() {};

    private final RestClient restClient;

    public BookingServiceClient(
            @org.springframework.beans.factory.annotation.Qualifier(
                    "loadBalancedRestClientBuilder")
            RestClient.Builder builder) {

        this.restClient = builder
                .baseUrl("http://bookingservice")
                .build();
    }

    public List<Map<String, Object>> getAllBookings() {
        return restClient.get()
                .uri("/api/bookings")
                .retrieve()
                .body(LIST_TYPE);
    }

    public Map<String, Object> getBooking(Long bookingId) {
        return restClient.get()
                .uri("/api/bookings/{id}", bookingId)
                .retrieve()
                .body(MAP_TYPE);
    }
}
