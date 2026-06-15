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
- **后台管理端 Admin MVP**

## 后台管理端

### 入口
前端 -> 我的 -> 管理后台

### 管理能力
- Banner 管理：维护首页轮播图和跳转目标
- 城市管理：维护城市基础内容
- 景点管理：维护景点、票价和游玩提示
- 攻略管理：维护攻略文章内容
- 路线管理：维护路线和路线明细入口
- 路线明细管理：按天分组管理路线节点

### 说明
- 当前后台为本地开发入口，生产环境需要管理员权限控制
- 图片字段使用 URL 输入，可用 picsum 随机图作为演示

## 本地运行

请查看 [docs/本地运行说明.md](docs/本地运行说明.md)。

## 接口文档

- Knife4j：http://localhost:8080/doc.html
- Swagger：http://localhost:8080/swagger-ui.html
- 首页接口：http://localhost:8080/api/home
- 搜索接口：http://localhost:8080/api/search?keyword=北京

## 当前状态

- 当前处于 MVP 阶段。
- 前端收藏相关操作暂时以 `userId = 1` 作为演示用户。
- 图片使用在线演示地址。
- 后续可扩展登录、评论、发布攻略、地图导航和完善后台管理权限等功能。