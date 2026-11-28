
package com.soa.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.soa.entity.ParkingSlot;
import com.soa.repository.ParkingSlotRepository;

@Service
public class ParkingSlotService {

    private final ParkingSlotRepository parkingSlotRepository;

    public ParkingSlotService(ParkingSlotRepository parkingSlotRepository) {
        this.parkingSlotRepository = parkingSlotRepository;
    }

    // Get all parking slots
    public List<ParkingSlot> getAllSlots() {
        return parkingSlotRepository.findAll();
    }

    // Get a slot by ID
    public ParkingSlot getSlotById(Long id) {
        return parkingSlotRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Parking slot not found with ID: " + id));
    }

    // Create a new parking slot
    public ParkingSlot createSlot(ParkingSlot slot) {
        validateSlotFields(slot);
        String normalizedSlotNumber = slot.getSlotNumber().trim();
        if (parkingSlotRepository.existsBySlotNumberIgnoreCase(normalizedSlotNumber)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Parking slot already exists with slot number: " + normalizedSlotNumber);
        }
        slot.setId(null);
        slot.setSlotNumber(normalizedSlotNumber);
        slot.setVehicleType(slot.getVehicleType().trim());
        return parkingSlotRepository.save(slot);
    }

    // Update an existing parking slot
    public ParkingSlot updateSlot(Long id, ParkingSlot updatedSlot) {
        validateSlotFields(updatedSlot);
        ParkingSlot existingSlot = getSlotById(id);
        String normalizedSlotNumber = updatedSlot.getSlotNumber().trim();
        if (parkingSlotRepository.existsBySlotNumberIgnoreCaseAndIdNot(normalizedSlotNumber, id)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Parking slot already exists with slot number: " + normalizedSlotNumber);
        }

        existingSlot.setSlotNumber(normalizedSlotNumber);
        existingSlot.setVehicleType(updatedSlot.getVehicleType().trim());
        existingSlot.setAvailable(updatedSlot.isAvailable());

        return parkingSlotRepository.save(existingSlot);
    }

    // Delete a parking slot
    public void deleteSlot(Long id) {
        ParkingSlot existingSlot = getSlotById(id);
        parkingSlotRepository.delete(existingSlot);
    }

    // Change availability of a parking slot
    public ParkingSlot updateAvailability(Long id, boolean available) {
        ParkingSlot slot = getSlotById(id);
        if (!available && !slot.isAvailable()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Parking slot is already unavailable");
        }
        slot.setAvailable(available);
        return parkingSlotRepository.save(slot);
    }

    private void validateSlotFields(ParkingSlot slot) {
        if (slot == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Parking slot payload is required");
        }
        if (slot.getSlotNumber() == null || slot.getSlotNumber().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Slot number is required");
        }
        if (slot.getVehicleType() == null || slot.getVehicleType().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Vehicle type is required");
        }
    }
}
