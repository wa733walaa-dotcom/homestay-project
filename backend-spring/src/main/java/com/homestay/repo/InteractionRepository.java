package com.homestay.repo;

import com.homestay.entity.Interaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface InteractionRepository extends JpaRepository<Interaction, Integer> {

    long countByUserId(Long userId);

    List<Interaction> findByUserId(Long userId);

    @Query(value = """
            SELECT DISTINCT user_id FROM user_listing_interaction
            WHERE listing_id IN (:listingIds) AND user_id <> :excludeUserId
            ORDER BY user_id ASC
            LIMIT :limit
            """, nativeQuery = true)
    List<Long> findNeighborUserIds(
            @Param("listingIds") List<Long> listingIds,
            @Param("excludeUserId") Long excludeUserId,
            @Param("limit") int limit
    );

    List<Interaction> findByUserIdIn(List<Long> userIds);

    @Query(value = """
            SELECT listing_id AS listingId, AVG(rating) AS avgR, COUNT(*) AS cnt
            FROM user_listing_interaction
            WHERE user_id IN (:userIds) AND listing_id NOT IN (:excludeListingIds)
            GROUP BY listing_id
            ORDER BY cnt DESC, avgR DESC
            LIMIT :lim
            """, nativeQuery = true)
    List<Object[]> cooccurAggregate(
            @Param("userIds") List<Long> userIds,
            @Param("excludeListingIds") List<Long> excludeListingIds,
            @Param("lim") int lim
    );

    @Query(value = """
            SELECT listing_id FROM user_listing_interaction
            WHERE user_id IN (:userIds) AND listing_id <> :listingId
            """, nativeQuery = true)
    List<Long> findListingIdsForCooccurCounter(
            @Param("userIds") List<Long> userIds,
            @Param("listingId") Long listingId
    );

    @Query(value = """
            SELECT DISTINCT user_id FROM user_listing_interaction
            WHERE listing_id = :listingId
            ORDER BY user_id ASC
            LIMIT :lim
            """, nativeQuery = true)
    List<Long> findDistinctUserIdsByListingIdLimited(@Param("listingId") Long listingId, @Param("lim") int lim);
}
