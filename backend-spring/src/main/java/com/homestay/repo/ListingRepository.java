package com.homestay.repo;

import com.homestay.entity.Listing;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

public interface ListingRepository extends JpaRepository<Listing, Long>, JpaSpecificationExecutor<Listing> {

    List<Listing> findByCityAndIdNotOrderByReviewsCountDescIdAsc(String city, Long id, Pageable pageable);

    List<Listing> findByIdNotOrderByReviewsCountDescIdAsc(Long id, Pageable pageable);

    List<Listing> findByIdNotInOrderByReviewsCountDescIdAsc(Collection<Long> ids, Pageable pageable);

    List<Listing> findByRoomTypeAndCityAndIdNotInOrderByReviewsCountDescIdAsc(
            String roomType,
            String city,
            Collection<Long> excludeIds,
            Pageable pageable
    );

    List<Listing> findByRoomTypeAndIdNotInOrderByReviewsCountDescIdAsc(
            String roomType,
            Collection<Long> excludeIds,
            Pageable pageable
    );

    List<Listing> findByRoomTypeAndCityOrderByReviewsCountDescIdAsc(String roomType, String city, Pageable pageable);

    List<Listing> findByRoomTypeOrderByReviewsCountDescIdAsc(String roomType, Pageable pageable);

    @Query("SELECT l.city, COUNT(l.id) FROM Listing l GROUP BY l.city ORDER BY COUNT(l.id) DESC")
    List<Object[]> distributionByCity(Pageable pageable);

    @Query("SELECT l.roomType, COUNT(l.id) FROM Listing l GROUP BY l.roomType ORDER BY COUNT(l.id) DESC")
    List<Object[]> distributionByRoomType();

    @Query("SELECT l.neighbourhood, COUNT(l.id) FROM Listing l WHERE l.neighbourhood IS NOT NULL GROUP BY l.neighbourhood ORDER BY COUNT(l.id) DESC")
    List<Object[]> distributionByNeighbourhood(Pageable pageable);

    @Query("SELECT l.city, AVG(l.price), MIN(l.price), MAX(l.price) FROM Listing l GROUP BY l.city ORDER BY AVG(l.price) DESC")
    List<Object[]> priceByCity(Pageable pageable);

    @Query("SELECT l.reviewsCount, l.price, l.id, l.city FROM Listing l WHERE l.reviewsCount > 0 ORDER BY l.reviewsCount DESC")
    List<Object[]> reviewScatter(Pageable pageable);

    @Query("SELECT l.city, SUM(l.reviewsCount) FROM Listing l GROUP BY l.city ORDER BY SUM(l.reviewsCount) DESC")
    List<Object[]> reviewSumByCity(Pageable pageable);
}
