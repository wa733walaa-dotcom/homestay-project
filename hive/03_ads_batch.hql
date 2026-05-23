-- ADS 层：批处理分析（离线数仓应用层，与 scripts/offline_analysis_pandas.py 指标对应）
-- 结果表为托管表，数据在 hive warehouse；可用 04_export_ads_inserts.hql 导出为 CSV 供归档或与业务库对照

USE homestay_dw;

SET hive.exec.dynamic.partition.mode=nonstrict;

-- 房源分布（按城市、房型）
DROP TABLE IF EXISTS ads_listing_distribution;
CREATE TABLE ads_listing_distribution STORED AS PARQUET AS
SELECT
  city,
  room_type,
  COUNT(*) AS listing_cnt
FROM dw_listings
GROUP BY city, room_type;

-- 价格分析（按城市）
DROP TABLE IF EXISTS ads_price_by_city;
CREATE TABLE ads_price_by_city STORED AS PARQUET AS
SELECT
  city,
  AVG(price) AS avg_price,
  MIN(price) AS min_price,
  MAX(price) AS max_price,
  PERCENTILE_APPROX(CAST(price AS DOUBLE), 0.25) AS p25_price,
  PERCENTILE_APPROX(CAST(price AS DOUBLE), 0.75) AS p75_price
FROM dw_listings
GROUP BY city;

-- 价格区间桶（全量分布，与前端价格带一致）
DROP TABLE IF EXISTS ads_price_buckets;
CREATE TABLE ads_price_buckets STORED AS PARQUET AS
SELECT
  CASE
    WHEN price IS NULL THEN 'unknown'
    WHEN price < 50 THEN '0-50'
    WHEN price < 100 THEN '50-100'
    WHEN price < 200 THEN '100-200'
    WHEN price < 500 THEN '200-500'
    ELSE '500+'
  END AS price_range,
  COUNT(*) AS listing_cnt
FROM dw_listings
GROUP BY
  CASE
    WHEN price IS NULL THEN 'unknown'
    WHEN price < 50 THEN '0-50'
    WHEN price < 100 THEN '50-100'
    WHEN price < 200 THEN '100-200'
    WHEN price < 500 THEN '200-500'
    ELSE '500+'
  END;

-- 评价热度 Top（与 Pandas 脚本条数一致便于对照）
DROP TABLE IF EXISTS ads_review_popularity;
CREATE TABLE ads_review_popularity STORED AS PARQUET AS
SELECT
  listing_id,
  name,
  city,
  neighbourhood,
  price,
  reviews_count
FROM dw_listings
WHERE reviews_count > 0
ORDER BY reviews_count DESC
LIMIT 5000;

-- 用户-房源交互汇总
DROP TABLE IF EXISTS ads_interaction_summary;
CREATE TABLE ads_interaction_summary STORED AS PARQUET AS
SELECT
  COUNT(DISTINCT user_id) AS user_cnt,
  COUNT(DISTINCT listing_id) AS listing_cnt,
  COUNT(*) AS interaction_cnt,
  AVG(rating) AS avg_rating
FROM dw_interactions;
