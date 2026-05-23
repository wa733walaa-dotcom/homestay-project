package com.homestay.repo;

import com.homestay.entity.ListingReview;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ListingReviewRepository extends JpaRepository<ListingReview, Long> {

    @Query("""
            SELECT r FROM ListingReview r
            WHERE r.listingId = :listingId
            ORDER BY CASE WHEN r.createdAt IS NULL THEN 1 ELSE 0 END ASC,
                     r.createdAt DESC,
                     r.id DESC
            """)
    List<ListingReview> findForListingDetail(@Param("listingId") Long listingId, org.springframework.data.domain.Pageable pageable);
}
