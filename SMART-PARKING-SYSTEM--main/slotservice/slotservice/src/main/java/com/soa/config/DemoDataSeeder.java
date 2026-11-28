package com.soa.config;

import java.util.List;

import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import com.soa.entity.ParkingSlot;
import com.soa.repository.ParkingSlotRepository;

@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DemoDataSeeder implements CommandLineRunner {

    private final ParkingSlotRepository parkingSlotRepository;

    public DemoDataSeeder(ParkingSlotRepository parkingSlotRepository) {
        this.parkingSlotRepository = parkingSlotRepository;
    }

    @Override
    public void run(String... args) {
        if (parkingSlotRepository.count() > 0) {
            return;
        }

        List<ParkingSlot> slots = List.of(
                createSlot("A-101", "CAR", true),
                createSlot("A-102", "CAR", false),
                createSlot("A-103", "BIKE", true),
                createSlot("B-201", "SUV", false),
                createSlot("B-202", "EV", true),
                createSlot("B-203", "CAR", false),
                createSlot("C-301", "BIKE", true),
                createSlot("C-302", "CAR", false)
        );
        parkingSlotRepository.saveAll(slots);
    }

    private ParkingSlot createSlot(String slotNumber, String vehicleType, boolean available) {
        ParkingSlot slot = new ParkingSlot();
        slot.setSlotNumber(slotNumber);
        slot.setVehicleType(vehicleType);
        slot.setAvailable(available);
        return slot;
    }
}
