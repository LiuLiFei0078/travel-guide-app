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
- uni-app 前端 MVP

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
- 后续可扩展登录、评论、发布攻略、地图导航和后台管理等功能。
