# 智能物流配送系统

> 基于 Vue3 + SpringBoot 3 的大学毕设项目

## 技术栈

| 层次 | 技术 |
|------|------|
| 前端 | Vue 3 · TypeScript · Vite · Element Plus · Pinia · ECharts · 高德地图 |
| 后端 | Spring Boot 3.2 · Spring Security · MyBatis-Plus · JWT |
| AI   | 智谱清言 GLM-4-Flash（派单决策 · 异常分析 · 订单预测） |
| 数据库 | MySQL 8 (utf8mb4) · Redis 7 |

---

## 快速启动

### 1. 初始化数据库

```sql
-- 在 MySQL 8 中执行：
source backend/src/main/resources/sql/init.sql
```

### 2. 配置 `application.yml`

```yaml
spring.datasource.password: 你的MySQL密码

zhipu.api.key: 你的智谱清言APIKey
amap.web.key: 你的高德Web服务Key
```

`index.html` 中的高德 JS API Key 也需替换：
```html
<script src="https://webapi.amap.com/maps?v=2.0&key=你的高德JSKey&...">
```

### 3. 启动后端

```bash
cd backend
mvn spring-boot:run
# 访问接口文档: http://localhost:8080/doc.html
```

### 4. 启动前端

```bash
cd frontend
npm install
npm run dev
# 访问: http://localhost:5173
```

---

## 测试账号

| 角色 | 用户名 | 密码 |
|------|--------|------|
| 管理员 | admin | admin123 |
| 普通用户 | user1 | admin123 |
| 配送员 | driver1 | admin123 |

---

## 项目结构

```
├── backend/                    # Spring Boot 后端
│   ├── src/main/java/com/logistics/
│   │   ├── controller/         # 控制器（Auth/User/Order/Warehouse/Vehicle/Dispatch/AI/Stat）
│   │   ├── service/            # 服务层
│   │   ├── mapper/             # MyBatis-Plus Mapper
│   │   ├── entity/             # 实体类（15张表）
│   │   ├── dto/                # 请求参数DTO
│   │   ├── vo/                 # 响应VO
│   │   ├── config/             # Security/WebSocket/Redis等配置
│   │   ├── security/           # JWT过滤器
│   │   ├── util/               # JwtUtil/FileUtil/ZhipuAiUtil/AmapUtil
│   │   ├── common/             # Result/PageResult/GlobalExceptionHandler/枚举
│   │   └── exception/          # 自定义异常
│   └── src/main/resources/
│       ├── application.yml
│       └── sql/init.sql        # 数据库初始化脚本
│
└── frontend/                   # Vue 3 前端
    └── src/
        ├── views/
        │   ├── auth/           # 登录/注册
        │   ├── admin/          # 管理员端（仪表盘/用户/订单/仓储/车辆/派单/统计/异常）
        │   ├── user/           # 用户端（首页/下单/订单/地址/个人中心）
        │   └── driver/         # 配送员端（任务/详情/导航/异常上报/业绩）
        ├── layouts/            # 三套布局（Admin/User/Driver）
        ├── store/              # Pinia（user/notify）
        ├── router/             # 路由 + 守卫
        ├── api/                # axios封装接口（auth/order/user/stat）
        └── utils/              # request.ts / websocket.ts
```

---

## 核心功能

### 管理员
- 用户/配送员管理（CRUD、认证审核、禁用）
- 全平台订单管理（查看、手动派单、关闭）
- 智能派单（规则配置：距离/负载/AI混合策略）
- 仓储管理（仓库、库存、出入库）
- 车辆管理（车辆绑定配送员）
- 统计报表（ECharts图表、ECharts热力图）
- AI 功能（订单预测报告、异常分析）
- 系统公告（WebSocket广播）

### 普通用户
- 快速下单（地址填写 + 高德地理编码 + 费用预估）
- 模拟支付
- 实时物流轨迹（时间线 + 地图展示）
- 确认签收 + 五星评价
- 收货地址管理

### 配送员
- 任务大厅（接单/取件/配送/送达）
- 导航功能（调用高德地图导航）
- 实时位置上报（30秒上报一次）
- 异常上报（含图片上传）
- 业绩统计（完单数/评分/收益）
- 实名认证

### AI 功能（智谱清言 GLM-4-Flash）
- 智能派单辅助决策（混合策略模式下）
- 异常原因分析
- 未来订单量预测
