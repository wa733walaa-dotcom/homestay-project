-- 将 ADS 结果导出为 HDFS 上的 CSV 目录（便于下载到本地与 data/analysis_output 对照）
-- 执行前请修改 EXPORT_BASE 为你的可写路径，例如 hdfs:///tmp/homestay_ads_export/
--
-- 用法示例（Beeline）：
--   beeline -u 'jdbc:hive2://...' -f hive/04_export_ads_to_hdfs_csv.hql
--
-- 注意：若集群禁止 INSERT OVERWRITE DIRECTORY，可改用：
--   beeline --showHeader=true --outputformat=csv2 -e "SELECT * FROM homestay_dw.ads_price_buckets" > ads_price_buckets.csv

USE homestay_dw;

-- 按需取消注释并替换路径（同一脚本内多次 OVERWRITE DIRECTORY 需不同路径）

-- INSERT OVERWRITE DIRECTORY 'hdfs:///tmp/homestay_ads_export/distribution'
-- ROW FORMAT DELIMITED FIELDS TERMINATED BY ','
-- SELECT city, room_type, listing_cnt FROM ads_listing_distribution;

-- INSERT OVERWRITE DIRECTORY 'hdfs:///tmp/homestay_ads_export/price_city'
-- ROW FORMAT DELIMITED FIELDS TERMINATED BY ','
-- SELECT * FROM ads_price_by_city;

-- INSERT OVERWRITE DIRECTORY 'hdfs:///tmp/homestay_ads_export/price_buckets'
-- ROW FORMAT DELIMITED FIELDS TERMINATED BY ','
-- SELECT * FROM ads_price_buckets;
