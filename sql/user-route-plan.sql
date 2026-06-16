SET NAMES utf8mb4;

USE travel_guide_app;

-- 用户保存的AI路线
CREATE TABLE IF NOT EXISTS user_route_plan (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    title VARCHAR(100) NOT NULL,
    city_name VARCHAR(50),
    days INT,
    preferences VARCHAR(255),
    pace VARCHAR(30),
    source VARCHAR(30) DEFAULT 'ai',
    status TINYINT DEFAULT 1,
    summary VARCHAR(500),
    cover_image VARCHAR(255),
    created_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- 用户AI路线站点
CREATE TABLE IF NOT EXISTS user_route_plan_stop (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    plan_id BIGINT NOT NULL,
    day_no INT,
    stop_order INT,
    amap_poi_id VARCHAR(64),
    spot_id BIGINT DEFAULT NULL,
    name VARCHAR(100) NOT NULL,
    address VARCHAR(255),
    longitude VARCHAR(50),
    latitude VARCHAR(50),
    image_url VARCHAR(255),
    description VARCHAR(1000),
    start_time VARCHAR(50),
    end_time VARCHAR(50),
    stay_minutes INT,
    checkin_tip VARCHAR(500),
    created_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- 用户AI路线交通
CREATE TABLE IF NOT EXISTS user_route_plan_transfer (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    plan_id BIGINT NOT NULL,
    from_stop_id BIGINT,
    to_stop_id BIGINT,
    from_stop_order INT,
    to_stop_order INT,
    from_name VARCHAR(100),
    to_name VARCHAR(100),
    mode VARCHAR(30),
    distance VARCHAR(50),
    duration VARCHAR(50),
    cost VARCHAR(50),
    summary VARCHAR(500),
    steps_json TEXT,
    created_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);