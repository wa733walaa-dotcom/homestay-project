package com.homestay.repo;

import com.homestay.entity.Booking;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface BookingRepository extends JpaRepository<Booking, Integer> {

    List<Booking> findByUserIdOrderByCheckInDescIdDesc(Integer userId);

    Optional<Booking> findByIdAndUserId(Integer id, Integer userId);

    Optional<Booking> findFirstByListingIdAndStatusNotAndCheckInBeforeAndCheckOutAfter(
            Long listingId,
            String status,
            LocalDate guestCheckOut,
            LocalDate guestCheckIn
    );
}
