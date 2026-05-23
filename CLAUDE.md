# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## 项目概述

全栈智能物流配送系统毕设项目，前后端分离架构，三种用户角色（管理员/用户/配送员）。

## 开发命令

### 数据库初始化
```sql
source backend/src/main/resources/sql/init.sql
```

### 后端（端口 8080）
```bash
cd backend
mvn spring-boot:run
mvn clean package -DskipTests   # 跳过测试打包
```

### 前端（端口 5173）
```bash
cd frontend
npm install
npm run dev
npm run build
```

API 文档：http://localhost:8080/doc.html（Knife4j）

## 技术栈

| 层次 | 技术 |
|------|------|
| 前端框架 | Vue 3.4 + TypeScript 5.2 + Vite 5.2 |
| 前端 UI | Element Plus 2.6、ECharts 5.5 |
| 状态管理 | Pinia 2.1 |
| HTTP | Axios（`src/utils/request.ts` 封装） |
| 实时通信 | STOMP over SockJS（`src/utils/websocket.ts`） |
| 后端框架 | Spring Boot 3.2.5 + Java 17 |
| ORM | MyBatis-Plus 3.5.5（逻辑删除已启用） |
| 认证 | JWT（JJWT 0.12.3）+ Spring Security |
| 数据库 | MySQL 8（`logistics_db`，utf8mb4） |
| 缓存 | Redis |
| AI | 智谱清言 GLM-4-Flash |
| 地图 | 高德地图 API（地理编码 + 驾车距离 + 导航） |

## 架构结构

### 前端 `frontend/src/`
```
views/          # 按角色划分：auth/ admin/ user/ driver/
layouts/        # AdminLayout / UserLayout / DriverLayout（三套独立导航）
store/          # user.ts（认证状态）、notify.ts（WebSocket 通知）
router/         # index.ts（路由配置 + 权限守卫，基于 role 重定向）
api/            # auth.ts / order.ts / user.ts / stat.ts（按模块封装）
utils/          # request.ts（Axios 拦截器）、websocket.ts
styles/         # 全局样式
```

Vite 代理：`/api` → `:8080`，`/uploads` → `:8080`，`/ws` → `:8080`（WebSocket）。

### 后端 `backend/src/main/java/com/logistics/`
```
controller/     # REST 接口，按角色/功能拆分
service/        # 业务层（含 impl/）
mapper/         # MyBatis-Plus Mapper 接口
entity/         # 15 张表对应实体
dto/            # 请求入参
vo/             # 响应出参
config/         # Security、WebSocket、Redis、MyBatis 等配置
security/       # JwtAuthFilter（Token 验证）、LoginUser（UserDetails 实现）
util/           # JwtUtil、FileUtil、ZhipuAiUtil、AmapUtil
common/         # Result<T>、PageResult<T>、全局异常处理、枚举
```

### API 路由规范
```
/api/auth/**      认证（登录/注册/登出/修改密码）
/api/user/**      用户管理
/api/order/**     订单全流程
/api/admin/**     管理员操作
/api/driver/**    配送员操作
/api/dispatch/**  派单逻辑（3 种策略：距离/负载/AI 混合）
/api/ai/**        AI 功能（预测、异常分析）
/api/stat/**      统计报表
/uploads/**       文件上传下载
/ws/**            WebSocket 实时通知
```

## 核心流程

### 认证流程
1. `POST /api/auth/login` 返回 JWT Token
2. 前端存入 Pinia `user.ts`，Axios 拦截器自动注入 `Authorization: Bearer {token}`
3. 后端 `JwtAuthFilter` 验证 Token，解析 `userId/username/role` 写入 SecurityContext
4. 接口用 `@PreAuthorize("hasRole('ADMIN')")` 等注解做权限控制

### 派单流程
1. 管理员触发派单 → `DispatchController` → `DispatchService`
2. 根据 `t_dispatch_rule` 中的策略选择算法（距离最近/负载最低/AI 辅助）
3. AI 策略调用 `ZhipuAiUtil` 请求 GLM-4-Flash 分析
4. 派单结果写 `t_dispatch_log`，并通过 WebSocket 推送通知给配送员

### 实时位置上报
- 配送员端每 30 秒调用 `/api/driver/location` 上报 GPS 坐标
- 轨迹写入 `t_order_track`
- 用户端轮询或通过 WebSocket 获取最新位置

### 统一响应格式
所有接口返回 `Result<T>`（`common/Result.java`），结构：
```json
{ "code": 200, "message": "success", "data": {} }
```

## 数据库关键表关系
- `t_user.role` 区分角色（ADMIN / USER / DRIVER）
- `t_order` 通过 `driver_id` 关联 `t_user`，通过 `dispatch_log_id` 关联 `t_dispatch_log`
- `t_driver_info` 以 `user_id` 一对一关联 `t_user`，存储位置、评分、认证状态
- 逻辑删除字段：`deleted`（MyBatis-Plus 自动过滤）

## 测试账号
```
管理员：admin / admin123
用户：user1 / admin123
配送员：driver1 / admin123
```

## 关键配置文件
- `backend/src/main/resources/application.yml`：数据源、Redis、JWT secret、高德 API Key、智谱 API Key、文件上传路径
- `frontend/vite.config.ts`：代理规则、自动导入配置
- `frontend/src/router/index.ts`：路由守卫和角色重定向逻辑
