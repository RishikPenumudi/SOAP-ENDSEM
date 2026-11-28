package com.soa.config;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.soa.client.SlotServiceClient;
import com.soa.entity.ParkingBooking;
import com.soa.repository.BookingRepository;

@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DemoDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final BookingRepository bookingRepository;
    private final SlotServiceClient slotServiceClient;

    public DemoDataSeeder(
            BookingRepository bookingRepository,
            SlotServiceClient slotServiceClient) {
        this.bookingRepository = bookingRepository;
        this.slotServiceClient = slotServiceClient;
    }

    @Override
    public void run(String... args) {
        if (bookingRepository.count() > 0) {
            return;
        }
        CompletableFuture.runAsync(this::seedWithRetry);
    }

    void seedWithRetry() {
        for (int attempt = 1; attempt <= 10; attempt++) {
            if (bookingRepository.count() > 0) {
                return;
            }
            try {
                List<Map<String, Object>> slots = slotServiceClient.getAllSlots();
                if (slots != null && !slots.isEmpty()) {
                    seedFromSlots(slots);
                    return;
                }
            } catch (Exception ex) {
                log.debug("Waiting for Slot Service before seeding bookings (attempt {}): {}", attempt, ex.getMessage());
            }
            try {
                Thread.sleep(4000);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                return;
            }
        }
        log.warn("Skipped demo booking seed after retries; Slot Service was not ready.");
    }

    void seedFromSlots(List<Map<String, Object>> slots) {
        if (bookingRepository.count() > 0 || slots == null || slots.isEmpty()) {
            return;
        }

        Map<String, Long> slotByNumber = new HashMap<>();
        for (Map<String, Object> slot : slots) {
            Object num = slot.get("slotNumber");
            Object idObj = slot.get("id");
            if (num != null && idObj instanceof Number idNum) {
                slotByNumber.put(num.toString(), idNum.longValue());
            }
        }

        LocalDateTime now = LocalDateTime.now();
        List<ParkingBooking> bookings = new ArrayList<>();

        addBooking(bookings, slotByNumber, "A-102", "AP16AB1234", "Rahul Kumar", "BOOKED", now.minusHours(5));
        addBooking(bookings, slotByNumber, "B-201", "TS09CD5678", "Priya Sharma", "BOOKED", now.minusHours(3));
        addBooking(bookings, slotByNumber, "B-203", "KA01EV9012", "Arjun Reddy", "BOOKED", now.minusHours(2));
        addBooking(bookings, slotByNumber, "C-302", "MH12EF3456", "Sneha Nair", "BOOKED", now.minusMinutes(45));
        addBooking(bookings, slotByNumber, "A-101", "AP07GH7890", "Vikram Patel", "CANCELLED", now.minusDays(1));
        addBooking(bookings, slotByNumber, "A-103", "TS08JK2345", "Ananya Rao", "CANCELLED", now.minusDays(2));

        if (!bookings.isEmpty()) {
            bookingRepository.saveAll(bookings);
        }
    }

    private void addBooking(
            List<ParkingBooking> target,
            Map<String, Long> slotByNumber,
            String slotNumber,
            String vehicleNumber,
            String ownerName,
            String status,
            LocalDateTime bookingTime) {
        Long slotId = slotByNumber.get(slotNumber);
        if (slotId == null) {
            return;
        }
        ParkingBooking booking = new ParkingBooking();
        booking.setSlotId(slotId);
        booking.setVehicleNumber(vehicleNumber);
        booking.setOwnerName(ownerName);
        booking.setStatus(status);
        booking.setBookingTime(bookingTime);
        target.add(booking);
    }
}
