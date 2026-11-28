
package com.soa.repository;

import com.soa.entity.ParkingSlot;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ParkingSlotRepository extends JpaRepository<ParkingSlot, Long> {

    boolean existsBySlotNumberIgnoreCase(String slotNumber);

    boolean existsBySlotNumberIgnoreCaseAndIdNot(String slotNumber, Long id);
}
