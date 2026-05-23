package com.homestay.repo;

import com.homestay.entity.UserListingBehavior;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface UserListingBehaviorRepository extends JpaRepository<UserListingBehavior, Integer> {

    @Query("""
            SELECT b.listingId, b.action, b.createdAt, l.roomType, l.propertyType, l.city, l.neighbourhood, l.price
            FROM UserListingBehavior b
            JOIN Listing l ON l.id = b.listingId
            WHERE b.appUserId = :uid
            ORDER BY b.createdAt DESC
            """)
    List<Object[]> findRecentWithListing(@Param("uid") Integer appUserId, org.springframework.data.domain.Pageable pageable);
}
