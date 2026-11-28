package com.soa.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import com.soa.entity.ParkingBooking;

public interface BookingRepository
        extends JpaRepository<ParkingBooking, Long> {

    boolean existsBySlotIdAndStatus(Long slotId, String status);

    List<ParkingBooking> findBySlotId(Long slotId);
}