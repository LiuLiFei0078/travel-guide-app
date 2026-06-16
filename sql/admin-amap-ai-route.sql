SET NAMES utf8mb4;

-- scenic_spot: 增加高德POI字段
-- 如果字段已存在，重复执行会提示 Duplicate column，执行前先检查
ALTER TABLE scenic_spot ADD COLUMN amap_poi_id VARCHAR(64) NULL;
ALTER TABLE scenic_spot ADD COLUMN formatted_address VARCHAR(255) NULL;

-- route_detail: 增加高德POI、交通、打卡建议字段
-- 如果字段已存在，重复执行会提示 Duplicate column，执行前先检查
ALTER TABLE route_detail ADD COLUMN amap_poi_id VARCHAR(64) NULL;
ALTER TABLE route_detail ADD COLUMN longitude VARCHAR(50) NULL;
ALTER TABLE route_detail ADD COLUMN latitude VARCHAR(50) NULL;
ALTER TABLE route_detail ADD COLUMN address VARCHAR(255) NULL;
ALTER TABLE route_detail ADD COLUMN transport_mode VARCHAR(30) NULL;
ALTER TABLE route_detail ADD COLUMN transport_distance VARCHAR(50) NULL;
ALTER TABLE route_detail ADD COLUMN transport_duration VARCHAR(50) NULL;
ALTER TABLE route_detail ADD COLUMN transport_cost VARCHAR(50) NULL;
ALTER TABLE route_detail ADD COLUMN transport_summary VARCHAR(500) NULL;
ALTER TABLE route_detail ADD COLUMN checkin_tip VARCHAR(500) NULL;