package com.soa.config;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.soa.client.BookingServiceClient;
import com.soa.entity.ParkingPayment;
import com.soa.repository.PaymentRepository;

@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DemoDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final PaymentRepository paymentRepository;
    private final BookingServiceClient bookingServiceClient;

    public DemoDataSeeder(
            PaymentRepository paymentRepository,
            BookingServiceClient bookingServiceClient) {
        this.paymentRepository = paymentRepository;
        this.bookingServiceClient = bookingServiceClient;
    }

    @Override
    public void run(String... args) {
        if (paymentRepository.count() > 0) {
            return;
        }
        CompletableFuture.runAsync(this::seedWithRetry);
    }

    void seedWithRetry() {
        for (int attempt = 1; attempt <= 12; attempt++) {
            if (paymentRepository.count() > 0) {
                return;
            }
            try {
                List<Map<String, Object>> bookings = bookingServiceClient.getAllBookings();
                if (bookings != null && !bookings.isEmpty()) {
                    seedFromBookings(bookings);
                    if (paymentRepository.count() > 0) {
                        return;
                    }
                }
            } catch (Exception ex) {
                log.debug("Waiting for Booking Service before seeding payments (attempt {}): {}", attempt, ex.getMessage());
            }
            try {
                Thread.sleep(4000);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                return;
            }
        }
        log.warn("Skipped demo payment seed after retries; no active bookings found.");
    }

    void seedFromBookings(List<Map<String, Object>> bookings) {
        if (paymentRepository.count() > 0 || bookings == null || bookings.isEmpty()) {
            return;
        }

        List<Long> activeBookingIds = bookings.stream()
                .filter(b -> "BOOKED".equals(b.get("status")) && b.get("id") instanceof Number)
                .map(b -> ((Number) b.get("id")).longValue())
                .toList();

        if (activeBookingIds.isEmpty()) {
            return;
        }

        double[] amounts = { 120.0, 250.0, 180.0, 150.0 };
        String[] methods = { "UPI", "CARD", "NETBANKING", "WALLET" };
        LocalDateTime now = LocalDateTime.now();

        List<ParkingPayment> payments = new ArrayList<>();
        for (int i = 0; i < Math.min(activeBookingIds.size(), amounts.length); i++) {
            ParkingPayment payment = new ParkingPayment();
            payment.setBookingId(activeBookingIds.get(i));
            payment.setAmount(amounts[i]);
            payment.setPaymentMethod(methods[i]);
            payment.setStatus("SUCCESS");
            payment.setPaymentTime(now.minusMinutes((i + 1) * 35L));
            payments.add(payment);
        }

        paymentRepository.saveAll(payments);
    }
}
