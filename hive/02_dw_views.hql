-- DW 层：明细与维度（由 ODS 映射；后续可在此做质量过滤、维度拉链等）

USE homestay_dw;

DROP VIEW IF EXISTS dw_listings;
CREATE VIEW dw_listings AS
SELECT
  listing_id,
  name,
  price,
  neighbourhood,
  district,
  city,
  room_type,
  latitude,
  longitude,
  reviews_count,
  property_type,
  accommodates,
  bedrooms,
  amenities,
  minimum_nights,
  maximum_nights,
  instant_bookable,
  review_scores_rating,
  review_scores_accuracy,
  review_scores_cleanliness,
  review_scores_checkin,
  review_scores_communication,
  review_scores_location,
  review_scores_value,
  host_is_superhost
FROM ods_listings_clean;

DROP VIEW IF EXISTS dw_interactions;
CREATE VIEW dw_interactions AS
SELECT
  user_id,
  listing_id,
  rating,
  interaction_type,
  CAST(created_at AS TIMESTAMP) AS created_at
FROM ods_interactions_clean;
