-- 民宿数据仓库：创建库（在 Hive CLI / Beeline 中执行，按集群修改 HDFS 路径）
-- 示例：hive -f hive/00_create_db.hql

CREATE DATABASE IF NOT EXISTS homestay_dw
  COMMENT '民宿推荐与数据分析'
  LOCATION 'hdfs:///user/hive/warehouse/homestay_dw.db';

USE homestay_dw;
