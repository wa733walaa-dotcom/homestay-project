-- ODS 层：贴源外部表，指向 HDFS 上由预处理导出的 CSV
-- 列顺序须与 data/processed/listings_clean.csv、interactions_clean.csv 完全一致（含 UTF-8 BOM 时首列表名仍匹配 skip.header）
--
-- 使用前请将 LOCATION 改为集群实际上传目录，例如：
--   hdfs dfs -mkdir -p /homestay/cleaned/listings /homestay/cleaned/interactions
--   hdfs dfs -put -f data/processed/listings_clean.csv /homestay/cleaned/listings/
--   hdfs dfs -put -f data/processed/interactions_clean.csv /homestay/cleaned/interactions/

USE homestay_dw;

DROP TABLE IF EXISTS ods_listings_clean;
CREATE EXTERNAL TABLE ods_listings_clean (
  listing_id BIGINT,
  name STRING,
  price DOUBLE,
  neighbourhood STRING,
  district STRING,
  city STRING,
  room_type STRING,
  latitude DOUBLE,
  longitude DOUBLE,
  reviews_count INT,
  property_type STRING,
  accommodates INT,
  bedrooms DOUBLE,
  amenities STRING,
  minimum_nights INT,
  maximum_nights INT,
  instant_bookable STRING,
  review_scores_rating DOUBLE,
  review_scores_accuracy DOUBLE,
  review_scores_cleanliness DOUBLE,
  review_scores_checkin DOUBLE,
  review_scores_communication DOUBLE,
  review_scores_location DOUBLE,
  review_scores_value DOUBLE,
  host_is_superhost STRING
)
ROW FORMAT SERDE 'org.apache.hadoop.hive.serde2.OpenCSVSerde'
WITH SERDEPROPERTIES (
  'separatorChar' = ',',
  'quoteChar' = '"',
  'escapeChar' = '\\'
)
STORED AS TEXTFILE
LOCATION 'hdfs:///homestay/cleaned/listings/'
TBLPROPERTIES ('skip.header.line.count' = '1');

DROP TABLE IF EXISTS ods_interactions_clean;
CREATE EXTERNAL TABLE ods_interactions_clean (
  user_id BIGINT,
  listing_id BIGINT,
  rating DOUBLE,
  interaction_type STRING,
  created_at STRING
)
ROW FORMAT SERDE 'org.apache.hadoop.hive.serde2.OpenCSVSerde'
WITH SERDEPROPERTIES (
  'separatorChar' = ',',
  'quoteChar' = '"',
  'escapeChar' = '\\'
)
STORED AS TEXTFILE
LOCATION 'hdfs:///homestay/cleaned/interactions/'
TBLPROPERTIES ('skip.header.line.count' = '1');
