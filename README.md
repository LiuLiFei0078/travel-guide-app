# 旅游攻略 App

旅游攻略 App 是一个面向城市旅行内容展示的 MVP 项目，包含后端接口、uni-app 前端页面、数据库初始化脚本和本地运行说明。

## 技术栈

- 后端：Spring Boot + MyBatis-Plus + MySQL
- 前端：uni-app + Vue3 + Vite

## 已完成功能

- 首页聚合
- 城市模块
- 景点模块
- 攻略模块
- 路线模块
- 收藏模块
- 统一搜索
- Banner 管理
- **智能行程规划 MVP**
- **用户游记 / 用户发布攻略**
- **后台管理端 Admin MVP**
- **管理员角色权限 MVP**

## 智能行程规划

### 入口
前端 -> 首页 -> 智能行程规划

### 能力
- 根据城市、旅行天数和旅行偏好生成每日行程建议
- 自动推荐当前城市相关攻略和路线
- 后端配置 DeepSeek API Key 后，可调用 DeepSeek Chat Completions 生成更自然的行程文案和每日安排
- 支持查看和清空最近一次本地规划结果
- **支持开放式 AI 路线规划：用户可输入多个想去地点，由后端结合高德 POI 和 DeepSeek 生成个性化路线**

### 说明
- 默认使用规则版智能规划，不配置 API Key 时不调用外部 AI 接口
- 如需启用 DeepSeek，请在本地终端设置 `AI_ENABLED=true` 和 `AI_API_KEY`，不要把真实 Key 写入配置文件或提交到 Git
- DeepSeek 调用失败时，后端会自动回退到规则版规划，前端返回结构保持不变
- 默认模型为 `deepseek-v4-flash`，也可通过 `AI_MODEL=deepseek-chat` 临时切换
- 规划结果保存在前端本地缓存，不持久化到数据库

本地启用示例：

```powershell
cd F:\projects\travel-guide-app\backend
$env:MYSQL_PASSWORD="你的MySQL密码"
$env:AI_ENABLED="true"
$env:AI_PROVIDER="deepseek"
$env:AI_API_KEY="你的DeepSeek API Key"
$env:AI_MODEL="deepseek-v4-flash"
$env:AI_BASE_URL="https://api.deepseek.com"
mvn spring-boot:run
```

## 用户游记

### 入口
- 前端 -> 首页 -> 用户游记
- 前端 -> 我的 -> 发布游记 / 我的游记
- 前端 -> 我的 -> 管理后台 -> 用户游记审核

### 能力
- 登录用户可发布自己的旅行攻略或游记
- 用户可查看我的游记、编辑和删除自己的内容
- 游记默认进入待审核状态，审核通过后展示在公开列表
- 管理员可审核通过、驳回或删除用户发布内容

### 说明
- 当前版本不做复杂富文本和图片上传
- 正文使用文本输入，封面图使用图片 URL
- 用户识别暂时基于前端当前登录用户 ID
- 用户游记审核接口会校验 `adminUserId` 对应用户的 `role` 是否为 `admin`

## 后台管理端

### 入口
- 普通用户登录：前端 -> 我的 -> 登录
- 管理员登录：前端 -> 我的 -> 管理员登录，或访问 `/pages/admin/login`
- 管理后台：管理员登录后 -> 我的 -> 管理后台

默认注册用户为普通用户，只有 `role = 'admin'` 的用户登录后才会显示管理后台入口。

### 管理能力
- Banner 管理：维护首页轮播图和跳转目标
- 城市管理：维护城市基础内容
- 景点管理：维护景点、票价和游玩提示
- 攻略管理：维护攻略文章内容
- 路线管理：维护路线和路线明细入口
- 路线明细管理：按天分组管理路线节点

### Admin 高德搜索选点
- 管理员在新增景点时，可通过高德搜索选择真实地点，自动填充名称、地址、经纬度
- 管理员在新增路线站点时，可通过高德搜索选择真实地点，自动填充站点信息
- 使用前端 `AmapPoiPicker` 组件，支持单选和多选模式

### Admin AI 生成官方路线
- 管理员在新增路线时，可选择多个高德地点，由 AI 自动规划天数、站点顺序、交通方式和打卡建议
- 一键保存为官方路线，保存到 `travel_route` + `route_detail`
- 保存接口需要管理员权限校验，非管理员调用会被拒绝
- AI 规划使用开放式 AI 路线规划接口，DeepSeek 不可用时自动回退到规则版

### 说明
- 当前后台使用 MVP 级别的 `role` 简单控制，生产环境需要使用 JWT / Spring Security 做真正鉴权
- 管理员登录页复用现有 `/api/users/login` 接口，只是在前端额外校验 `role`
- 普通用户即使在管理员登录页登录，也会提示无管理员权限，不能进入后台
- 图片字段使用 URL 输入，可用 picsum 随机图作为演示

### 管理员初始化

先执行角色字段脚本：

```sql
source sql/user-role.sql;
```

然后按需把指定用户设置为管理员，不要把真实账号写入代码：

```sql
UPDATE `user` SET `role` = 'admin' WHERE `username` = '你的用户名';
```

## 路线详情地图

路线详情页支持地图化路线展示：

- 未配置高德地图 Key 时，自动使用前端模拟路线图，不影响路线详情、站点、交通方式和打卡位展示
- 配置高德地图 Web JS API Key 后，H5 页面会加载真实高德地图，展示景点 marker、顺序连线和相邻站点路线规划
- 路线详情页支持彩色 marker、点击 marker 弹出 InfoWindow 景点卡片和交通路线规划
- 支持打车/驾车、公交/地铁、步行、骑行四种交通方式，规划失败时自动显示默认交通建议

本地启用高德地图示例：

```text
frontend/.env.local
VITE_AMAP_JS_KEY=你的高德Web JS API Key
VITE_AMAP_SECURITY_JS_CODE=你的高德securityJsCode
```

不要提交 `frontend/.env.local`，也不要把真实高德 Key 写入源码或文档。当前真实地图能力仅面向 H5 本地演示，App 原生打包可能需要后续适配。

## 高德 Web 服务

后端支持高德 Web 服务接口，用于 POI 搜索、地理编码和路线规划。

### 入口
前端可通过 `/api/amap` 路径调用后端代理的高德接口。

### 能力
- POI 搜索：根据关键词搜索景点、酒店、餐厅等地点
- 地理编码：将地址转换为经纬度坐标
- 路线规划：支持驾车、公交、步行、骑行四种交通方式

### 说明
- 未配置高德 Web 服务 Key 时，接口会返回明确失败信息，不会 500
- 前端地图 JS API Key（`VITE_AMAP_JS_KEY`）和后端 Web 服务 Key（`AMAP_WEB_SERVICE_KEY`）是两类配置，分别使用
- **后端 `AMAP_WEB_SERVICE_KEY` 必须使用高德控制台的"Web服务"类型 Key，不能使用"Web端(JS API)"类型 Key，否则会返回 USERKEY_PLAT_NOMATCH 错误**

本地启用示例：

```powershell
cd F:\projects\travel-guide-app\backend
$env:MYSQL_PASSWORD="你的MySQL密码"
$env:AMAP_ENABLED="true"
$env:AMAP_WEB_SERVICE_KEY="你的高德Web服务Key"
$env:AMAP_BASE_URL="https://restapi.amap.com"
mvn spring-boot:run
```

不要把 `AMAP_WEB_SERVICE_KEY` 写入配置文件或提交到 Git。

## 开放式 AI 路线规划

后端提供开放式 AI 路线规划接口，支持用户自定义多个想去地点。

### 入口
- 后端接口：`POST /api/ai-trip-planner/generate-open`

### 能力
- 用户输入城市、天数、多个想去地点、偏好、节奏、交通方式偏好、额外要求
- **支持"不限城市/全国搜索"：选择不限城市时，cityName 传空字符串，高德 POI 搜索 city 参数为空，实现全国范围搜索**
- 后端通过高德 Web 服务搜索真实 POI（需要配置 `AMAP_WEB_SERVICE_KEY`）
- 后端通过高德 planRoute 获取相邻站点的交通参考
- 多个地点关键词支持按空格、逗号、顿号、分号、换行、斜杠、竖线分隔，后端自动拆分后逐个搜索，不拼成超长 keyword
- 后端调用 DeepSeek 基于真实 POI 和交通参考生成路线
- 返回结构包含 `dailyPlans`、`allStops`、`transfers`
- DeepSeek 不可用时自动回退到规则版生成，返回 `source="rule-fallback"`

### 说明
- DeepSeek Key 从环境变量 `AI_API_KEY` 读取，高德 Web 服务 Key 从 `AMAP_WEB_SERVICE_KEY` 读取
- 用户输入多个地点时，只使用高德返回的真实 POI，不编造经纬度或 amapPoiId
- 未配置高德 Key 时，如果只提供 `placeKeywords` 而无 `selectedPois`，会返回明确失败信息
- 当前版本支持 AI 生成路线、Admin 官方路线保存和用户端 AI 路线收藏功能

## Admin AI 官方路线保存

### 入口
- 后端接口：`POST /api/routes/save-from-ai`

### 能力
- 管理员将 AI 生成的路线保存为官方路线
- 保存到 `travel_route` + `route_detail`，使用事务保证数据一致性
- 校验 `adminUserId` 是否为管理员，非管理员返回权限不足

### 说明
- `adminUserId` 必填，需对应用户的 `role` 为 `admin`
- 保存时自动填充 title、cityId、days、summary、coverImage、status=1
- route_detail 填写站点信息（dayNo、spotId、amapPoiId、longitude、latitude、address、checkinTip）和交通信息（transportMode、transportDistance、transportDuration、transportCost、transportSummary）
- 路线上传到 `travel_route` 和 `route_detail` 表后，普通用户路线列表和路线详情页即可查看

## 我的 AI 路线攻略

### 入口
前端 -> 我的 -> 我的AI路线

### 能力
- 智能规划生成结果可保存到我的路线攻略
- 我的路线列表展示已保存的 AI 路线：标题、城市、天数、摘要、创建时间
- 点击进入路线详情，按天展示每天站点、交通信息、打卡建议
- 有 spotId 时显示"查看景点详情"，有 amapPoiId 时显示"来自高德地图地点"
- 支持删除已保存路线（软删除）

### 后端接口
- `POST /api/user-route-plans/save-from-ai`：保存 AI 路线，返回 planId
- `GET /api/user-route-plans/my?userId=1&page=1&size=10`：查询我的路线列表
- `GET /api/user-route-plans/{id}?userId=1`：查询路线详情（含 stops/transfers/dailyPlans）
- `DELETE /api/user-route-plans/{id}?userId=1`：删除我的路线（软删除）

### 说明
- 用户只能查看和删除自己的路线
- 未登录时提示先登录
- 不存在 DB 层面的用户身份校验，仅通过 userId 参数区分

## APK / 真机调试

APK 安装到手机后，`localhost` 指向手机自身，无法访问电脑上的后端。打包前需要配置前端 API 地址为电脑局域网 IP。

### 前置条件

1. 电脑和手机连接同一个局域网（同一 Wi-Fi）。
2. 后端 Spring Boot 运行在电脑上。
3. Windows 查看电脑局域网 IP：`ipconfig`，找 WLAN 或以太网 IPv4 地址。

### 配置步骤

1. 复制环境变量示例文件：

```powershell
cd F:\projects\travel-guide-app\frontend
copy .env.example .env.local
```

2. 编辑 `frontend/.env.local`，将 `VITE_API_BASE_URL` 改为电脑局域网 IP：

```env
VITE_API_BASE_URL=http://你的电脑局域网IP:8080
VITE_AMAP_JS_KEY=你的高德Web JS API Key
VITE_AMAP_SECURITY_JS_CODE=你的高德securityJsCode
```

3. 先验证手机能访问后端：手机浏览器访问 `http://你的电脑局域网IP:8080/api/home`，应看到 JSON 返回。

4. 如果手机访问不到，检查 Windows 防火墙是否放行 8080 端口。

5. 验证通过后再打包 APK / 安装到手机。

### 说明

- 不要把局域网 IP 写死到源码，只配置在 `.env.local`（不提交 Git）。
- H5 开发时 `VITE_API_BASE_URL` 默认 `http://localhost:8080`，无需额外配置。
- 前端高德地图 JS Key 配置在 `VITE_AMAP_JS_KEY` / `VITE_AMAP_SECURITY_JS_CODE`。
- 后端高德 Web 服务 Key 配置在 IDEA 后端运行环境变量 `AMAP_WEB_SERVICE_KEY`。
- DeepSeek Key 配置在 IDEA 后端运行环境变量 `AI_API_KEY`。

## 本地运行

请查看 [docs/本地运行说明.md](docs/本地运行说明.md)。

## 文档索引

- [本地运行说明](docs/本地运行说明.md)
- [接口清单](docs/接口清单.md)
- [演示流程](docs/演示流程.md)
- [项目总结](docs/项目总结.md)
- [需求文档](docs/旅游攻略App需求文档.md)

## 接口文档

- Knife4j：http://localhost:8080/doc.html
- Swagger：http://localhost:8080/swagger-ui.html
- 前端首页：http://localhost:5173/
- 首页接口：http://localhost:8080/api/home
- 搜索接口：http://localhost:8080/api/search?keyword=北京
- 智能规划选项：http://localhost:8080/api/trip-planner/options

## 当前状态

- 当前处于 MVP 阶段。
- 前端收藏相关操作暂时以 `userId = 1` 作为演示用户。
- 图片使用在线演示地址。
- 后续可扩展评论、发布攻略、地图导航、AI 行程规划和完善后台管理权限等功能。
