USE travel_guide_app;

-- Demo cities
INSERT INTO city (name, cover_image, description, sort, status)
SELECT '北京', 'https://picsum.photos/800/400?random=101', '北京是中国首都，拥有故宫、长城、颐和园等经典旅行目的地。', 1, 1
WHERE NOT EXISTS (SELECT 1 FROM city WHERE name = '北京');

INSERT INTO city (name, cover_image, description, sort, status)
SELECT '上海', 'https://picsum.photos/800/400?random=102', '上海融合城市天际线、历史街区与主题乐园，适合周末短途旅行。', 2, 1
WHERE NOT EXISTS (SELECT 1 FROM city WHERE name = '上海');

INSERT INTO city (name, cover_image, description, sort, status)
SELECT '成都', 'https://picsum.photos/800/400?random=103', '成都以慢生活、美食和熊猫闻名，是休闲旅行的热门城市。', 3, 1
WHERE NOT EXISTS (SELECT 1 FROM city WHERE name = '成都');

-- Demo scenic spots
INSERT INTO scenic_spot (city_id, name, cover_image, address, latitude, longitude, open_time, ticket_price, description, tips, sort, status)
SELECT (SELECT id FROM city WHERE name = '北京' ORDER BY id LIMIT 1), '故宫博物院', 'https://picsum.photos/800/400?random=201', '北京市东城区景山前街4号', 39.916345, 116.397155, '08:30-17:00', '60元', '明清两代皇家宫殿，也是北京最具代表性的历史文化景点之一。', '建议提前预约门票，避开节假日高峰。', 1, 1
WHERE NOT EXISTS (SELECT 1 FROM scenic_spot WHERE name = '故宫博物院');

INSERT INTO scenic_spot (city_id, name, cover_image, address, latitude, longitude, open_time, ticket_price, description, tips, sort, status)
SELECT (SELECT id FROM city WHERE name = '北京' ORDER BY id LIMIT 1), '颐和园', 'https://picsum.photos/800/400?random=202', '北京市海淀区新建宫门路19号', 39.999667, 116.275444, '06:00-20:00', '30元', '中国古典皇家园林代表，可沿昆明湖漫步并登万寿山观景。', '园区较大，建议预留半天时间。', 2, 1
WHERE NOT EXISTS (SELECT 1 FROM scenic_spot WHERE name = '颐和园');

INSERT INTO scenic_spot (city_id, name, cover_image, address, latitude, longitude, open_time, ticket_price, description, tips, sort, status)
SELECT (SELECT id FROM city WHERE name = '北京' ORDER BY id LIMIT 1), '八达岭长城', 'https://picsum.photos/800/400?random=203', '北京市延庆区G6京藏高速58号出口', 40.359759, 116.020187, '07:30-18:00', '40元', '保存较完整、交通便利的长城段落，适合第一次游览长城的游客。', '冬季风大，建议注意保暖。', 3, 1
WHERE NOT EXISTS (SELECT 1 FROM scenic_spot WHERE name = '八达岭长城');

INSERT INTO scenic_spot (city_id, name, cover_image, address, latitude, longitude, open_time, ticket_price, description, tips, sort, status)
SELECT (SELECT id FROM city WHERE name = '上海' ORDER BY id LIMIT 1), '外滩', 'https://picsum.photos/800/400?random=204', '上海市黄浦区中山东一路', 31.240118, 121.490031, '全天开放', '免费', '外滩可远眺陆家嘴天际线，也能欣赏万国建筑群。', '夜景较受欢迎，傍晚前后适合拍照。', 1, 1
WHERE NOT EXISTS (SELECT 1 FROM scenic_spot WHERE name = '外滩');

INSERT INTO scenic_spot (city_id, name, cover_image, address, latitude, longitude, open_time, ticket_price, description, tips, sort, status)
SELECT (SELECT id FROM city WHERE name = '上海' ORDER BY id LIMIT 1), '上海迪士尼度假区', 'https://picsum.photos/800/400?random=205', '上海市浦东新区川沙新镇黄赵路310号', 31.144343, 121.657463, '09:00-21:00', '以官方当日票价为准', '大型主题乐园，适合亲子、情侣和朋友结伴游玩。', '建议提前购买门票并规划热门项目。', 2, 1
WHERE NOT EXISTS (SELECT 1 FROM scenic_spot WHERE name = '上海迪士尼度假区');

INSERT INTO scenic_spot (city_id, name, cover_image, address, latitude, longitude, open_time, ticket_price, description, tips, sort, status)
SELECT (SELECT id FROM city WHERE name = '成都' ORDER BY id LIMIT 1), '宽窄巷子', 'https://picsum.photos/800/400?random=206', '成都市青羊区长顺上街', 30.667657, 104.056269, '全天开放', '免费', '成都代表性的历史文化街区，适合体验茶馆、小吃和慢生活。', '商业街区人流较多，建议错峰游览。', 1, 1
WHERE NOT EXISTS (SELECT 1 FROM scenic_spot WHERE name = '宽窄巷子');

INSERT INTO scenic_spot (city_id, name, cover_image, address, latitude, longitude, open_time, ticket_price, description, tips, sort, status)
SELECT (SELECT id FROM city WHERE name = '成都' ORDER BY id LIMIT 1), '成都大熊猫繁育研究基地', 'https://picsum.photos/800/400?random=207', '成都市成华区熊猫大道1375号', 30.738488, 104.148186, '07:30-18:00', '55元', '近距离观察大熊猫生活状态的热门景区。', '上午熊猫较活跃，建议早点到达。', 2, 1
WHERE NOT EXISTS (SELECT 1 FROM scenic_spot WHERE name = '成都大熊猫繁育研究基地');

-- Demo guide articles
INSERT INTO guide_article (city_id, title, cover_image, summary, content, tags, view_count, sort, status)
SELECT (SELECT id FROM city WHERE name = '北京' ORDER BY id LIMIT 1), '北京两日游经典攻略', 'https://picsum.photos/800/400?random=301', '适合第一次来北京的经典两日游路线。', '第一天游览故宫博物院、景山公园和南锣鼓巷；第二天前往颐和园和八达岭长城。行程紧凑但覆盖北京代表性景点。', '北京,两日游,故宫,长城,自由行', 120, 1, 1
WHERE NOT EXISTS (SELECT 1 FROM guide_article WHERE title = '北京两日游经典攻略');

INSERT INTO guide_article (city_id, title, cover_image, summary, content, tags, view_count, sort, status)
SELECT (SELECT id FROM city WHERE name = '上海' ORDER BY id LIMIT 1), '上海周末游攻略', 'https://picsum.photos/800/400?random=302', '用一个周末体验上海城市风光与主题乐园。', '周六可安排外滩、南京路和陆家嘴，周日根据兴趣选择上海迪士尼或武康路街区。建议提前预订热门景点门票。', '上海,周末游,外滩,迪士尼', 96, 2, 1
WHERE NOT EXISTS (SELECT 1 FROM guide_article WHERE title = '上海周末游攻略');

INSERT INTO guide_article (city_id, title, cover_image, summary, content, tags, view_count, sort, status)
SELECT (SELECT id FROM city WHERE name = '成都' ORDER BY id LIMIT 1), '成都美食与休闲两日游', 'https://picsum.photos/800/400?random=303', '适合慢节奏旅行的成都美食与休闲路线。', '第一天游览宽窄巷子、人民公园和太古里，第二天前往熊猫基地，再安排火锅或川菜体验。', '成都,美食,熊猫,休闲游', 88, 3, 1
WHERE NOT EXISTS (SELECT 1 FROM guide_article WHERE title = '成都美食与休闲两日游');

INSERT INTO guide_article (city_id, title, cover_image, summary, content, tags, view_count, sort, status)
SELECT NULL, '第一次自由行避坑指南', 'https://picsum.photos/800/400?random=304', '适合旅行新手收藏的行前准备清单。', '提前确认交通、住宿、证件和景点预约信息；热门城市建议错峰出行，保留弹性时间，并把重要订单离线保存。', '自由行,旅行准备,避坑,新手', 150, 4, 1
WHERE NOT EXISTS (SELECT 1 FROM guide_article WHERE title = '第一次自由行避坑指南');

-- Demo travel routes
INSERT INTO travel_route (city_id, title, cover_image, summary, days, sort, status)
SELECT (SELECT id FROM city WHERE name = '北京' ORDER BY id LIMIT 1), '北京经典两日游', 'https://picsum.photos/800/400?random=401', '故宫、颐和园与长城组合，适合第一次到北京。', 2, 1, 1
WHERE NOT EXISTS (SELECT 1 FROM travel_route WHERE title = '北京经典两日游');

INSERT INTO travel_route (city_id, title, cover_image, summary, days, sort, status)
SELECT (SELECT id FROM city WHERE name = '上海' ORDER BY id LIMIT 1), '上海城市风光一日游', 'https://picsum.photos/800/400?random=402', '外滩、南京路与陆家嘴城市风光路线。', 1, 2, 1
WHERE NOT EXISTS (SELECT 1 FROM travel_route WHERE title = '上海城市风光一日游');

INSERT INTO travel_route (city_id, title, cover_image, summary, days, sort, status)
SELECT (SELECT id FROM city WHERE name = '成都' ORDER BY id LIMIT 1), '成都休闲美食两日游', 'https://picsum.photos/800/400?random=403', '熊猫、老街区与成都美食的轻松组合。', 2, 3, 1
WHERE NOT EXISTS (SELECT 1 FROM travel_route WHERE title = '成都休闲美食两日游');

-- Demo route details
INSERT INTO route_detail (route_id, spot_id, day_no, sort, title, description)
SELECT (SELECT id FROM travel_route WHERE title = '北京经典两日游' ORDER BY id LIMIT 1),
       (SELECT id FROM scenic_spot WHERE name = '故宫博物院' ORDER BY id LIMIT 1),
       1, 1, '第一天上午：故宫博物院', '上午游览故宫博物院，感受北京中轴线上的皇家建筑。'
WHERE NOT EXISTS (SELECT 1 FROM route_detail WHERE route_id = (SELECT id FROM travel_route WHERE title = '北京经典两日游' ORDER BY id LIMIT 1) AND title = '第一天上午：故宫博物院');

INSERT INTO route_detail (route_id, spot_id, day_no, sort, title, description)
SELECT (SELECT id FROM travel_route WHERE title = '北京经典两日游' ORDER BY id LIMIT 1),
       (SELECT id FROM scenic_spot WHERE name = '颐和园' ORDER BY id LIMIT 1),
       1, 2, '第一天下午：颐和园', '下午前往颐和园，沿昆明湖和长廊慢慢游览。'
WHERE NOT EXISTS (SELECT 1 FROM route_detail WHERE route_id = (SELECT id FROM travel_route WHERE title = '北京经典两日游' ORDER BY id LIMIT 1) AND title = '第一天下午：颐和园');

INSERT INTO route_detail (route_id, spot_id, day_no, sort, title, description)
SELECT (SELECT id FROM travel_route WHERE title = '北京经典两日游' ORDER BY id LIMIT 1),
       (SELECT id FROM scenic_spot WHERE name = '八达岭长城' ORDER BY id LIMIT 1),
       2, 1, '第二天：八达岭长城', '第二天前往八达岭长城，建议提前规划交通和返程时间。'
WHERE NOT EXISTS (SELECT 1 FROM route_detail WHERE route_id = (SELECT id FROM travel_route WHERE title = '北京经典两日游' ORDER BY id LIMIT 1) AND title = '第二天：八达岭长城');

INSERT INTO route_detail (route_id, spot_id, day_no, sort, title, description)
SELECT (SELECT id FROM travel_route WHERE title = '上海城市风光一日游' ORDER BY id LIMIT 1),
       (SELECT id FROM scenic_spot WHERE name = '外滩' ORDER BY id LIMIT 1),
       1, 1, '上午：外滩漫步', '从外滩开始，欣赏黄浦江两岸风光。'
WHERE NOT EXISTS (SELECT 1 FROM route_detail WHERE route_id = (SELECT id FROM travel_route WHERE title = '上海城市风光一日游' ORDER BY id LIMIT 1) AND title = '上午：外滩漫步');

INSERT INTO route_detail (route_id, spot_id, day_no, sort, title, description)
SELECT (SELECT id FROM travel_route WHERE title = '上海城市风光一日游' ORDER BY id LIMIT 1),
       NULL,
       1, 2, '下午：南京路与陆家嘴', '下午可逛南京路步行街，傍晚前往陆家嘴看城市夜景。'
WHERE NOT EXISTS (SELECT 1 FROM route_detail WHERE route_id = (SELECT id FROM travel_route WHERE title = '上海城市风光一日游' ORDER BY id LIMIT 1) AND title = '下午：南京路与陆家嘴');

INSERT INTO route_detail (route_id, spot_id, day_no, sort, title, description)
SELECT (SELECT id FROM travel_route WHERE title = '成都休闲美食两日游' ORDER BY id LIMIT 1),
       (SELECT id FROM scenic_spot WHERE name = '成都大熊猫繁育研究基地' ORDER BY id LIMIT 1),
       1, 1, '第一天上午：熊猫基地', '上午前往熊猫基地，尽量早点到达。'
WHERE NOT EXISTS (SELECT 1 FROM route_detail WHERE route_id = (SELECT id FROM travel_route WHERE title = '成都休闲美食两日游' ORDER BY id LIMIT 1) AND title = '第一天上午：熊猫基地');

INSERT INTO route_detail (route_id, spot_id, day_no, sort, title, description)
SELECT (SELECT id FROM travel_route WHERE title = '成都休闲美食两日游' ORDER BY id LIMIT 1),
       (SELECT id FROM scenic_spot WHERE name = '宽窄巷子' ORDER BY id LIMIT 1),
       1, 2, '第一天下午：宽窄巷子', '下午回到市区，在宽窄巷子体验茶馆和小吃。'
WHERE NOT EXISTS (SELECT 1 FROM route_detail WHERE route_id = (SELECT id FROM travel_route WHERE title = '成都休闲美食两日游' ORDER BY id LIMIT 1) AND title = '第一天下午：宽窄巷子');

-- Demo banners
INSERT INTO banner (title, image_url, link_type, link_id, sort, status)
SELECT '北京经典旅行推荐', 'https://picsum.photos/800/400?random=501', 'city', (SELECT id FROM city WHERE name = '北京' ORDER BY id LIMIT 1), 1, 1
WHERE NOT EXISTS (SELECT 1 FROM banner WHERE title = '北京经典旅行推荐');

INSERT INTO banner (title, image_url, link_type, link_id, sort, status)
SELECT '上海周末灵感', 'https://picsum.photos/800/400?random=502', 'city', (SELECT id FROM city WHERE name = '上海' ORDER BY id LIMIT 1), 2, 1
WHERE NOT EXISTS (SELECT 1 FROM banner WHERE title = '上海周末灵感');

INSERT INTO banner (title, image_url, link_type, link_id, sort, status)
SELECT '成都慢生活路线', 'https://picsum.photos/800/400?random=503', 'route', (SELECT id FROM travel_route WHERE title = '成都休闲美食两日游' ORDER BY id LIMIT 1), 3, 1
WHERE NOT EXISTS (SELECT 1 FROM banner WHERE title = '成都慢生活路线');
