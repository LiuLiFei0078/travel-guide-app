USE travel_guide_app;

CREATE TABLE IF NOT EXISTS user_behavior (
id BIGINT PRIMARY KEY AUTO_INCREMENT,
user_id BIGINT NOT NULL COMMENT '用户ID',
behavior_type VARCHAR(50) NOT NULL COMMENT 'VIEW, FAVORITE, SEARCH, SAVE_ROUTE',
target_type VARCHAR(50) NOT NULL COMMENT 'CITY, SPOT, GUIDE, ROUTE, KEYWORD',
target_id BIGINT DEFAULT NULL COMMENT '目标ID',
keyword VARCHAR(100) DEFAULT NULL COMMENT '搜索关键词',
city_id BIGINT DEFAULT NULL COMMENT '城市ID',
score INT DEFAULT 1 COMMENT '行为权重',
created_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
INDEX idx_user_id (user_id),
INDEX idx_user_behavior (user_id, behavior_type),
INDEX idx_user_target (user_id, target_type, target_id),
INDEX idx_user_city (user_id, city_id)
) COMMENT='用户行为记录表';
