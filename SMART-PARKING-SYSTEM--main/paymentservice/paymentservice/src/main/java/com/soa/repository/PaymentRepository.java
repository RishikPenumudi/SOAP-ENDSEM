package com.soa.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import com.soa.entity.ParkingPayment;

public interface PaymentRepository
        extends JpaRepository<ParkingPayment, Long> {

    List<ParkingPayment> findByBookingId(Long bookingId);
}
