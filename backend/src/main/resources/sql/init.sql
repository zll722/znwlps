-- ========================================================
-- 智能物流配送系统 数据库初始化脚本
-- 数据库：logistics_db  字符集：utf8mb4
-- ========================================================

CREATE DATABASE IF NOT EXISTS logistics_db
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE logistics_db;

-- --------------------------------------------------------
-- 1. 统一用户表
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_user (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    username    VARCHAR(50)  NOT NULL COMMENT '用户名/手机号',
    password    VARCHAR(100) NOT NULL COMMENT '密码(BCrypt)',
    role        TINYINT      NOT NULL DEFAULT 2 COMMENT '0管理员 1配送员 2普通用户',
    real_name   VARCHAR(30)  DEFAULT NULL COMMENT '真实姓名',
    phone       VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
    avatar      VARCHAR(255) DEFAULT NULL COMMENT '头像路径',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '0禁用 1启用',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted     TINYINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='统一用户表';

-- --------------------------------------------------------
-- 2. 配送员扩展信息
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_driver_info (
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    user_id        BIGINT        NOT NULL COMMENT '关联t_user.id',
    id_card        VARCHAR(18)   DEFAULT NULL COMMENT '身份证号',
    id_card_front  VARCHAR(255)  DEFAULT NULL COMMENT '身份证正面',
    id_card_back   VARCHAR(255)  DEFAULT NULL COMMENT '身份证背面',
    auth_status    TINYINT       NOT NULL DEFAULT 0 COMMENT '0待审核 1通过 2拒绝',
    auth_remark    VARCHAR(200)  DEFAULT NULL COMMENT '审核备注',
    work_area      VARCHAR(255)  DEFAULT NULL COMMENT '擅长配送区域',
    online_status  TINYINT       NOT NULL DEFAULT 0 COMMENT '0离线 1在线',
    current_lat    DECIMAL(10,7) DEFAULT NULL COMMENT '当前纬度',
    current_lng    DECIMAL(10,7) DEFAULT NULL COMMENT '当前经度',
    location_time  DATETIME      DEFAULT NULL COMMENT '位置更新时间',
    rating         DECIMAL(3,2)  NOT NULL DEFAULT 5.00 COMMENT '综合评分',
    total_orders   INT           NOT NULL DEFAULT 0 COMMENT '累计完单数',
    today_orders   INT           NOT NULL DEFAULT 0 COMMENT '今日完单数',
    create_time    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='配送员扩展信息';

-- --------------------------------------------------------
-- 3. 用户收货地址
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_address (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    user_id     BIGINT       NOT NULL COMMENT '用户ID',
    receiver    VARCHAR(50)  NOT NULL COMMENT '收件人',
    phone       VARCHAR(20)  NOT NULL COMMENT '联系电话',
    province    VARCHAR(30)  DEFAULT NULL,
    city        VARCHAR(30)  DEFAULT NULL,
    district    VARCHAR(30)  DEFAULT NULL,
    detail      VARCHAR(200) NOT NULL COMMENT '详细地址',
    lat         DECIMAL(10,7) DEFAULT NULL,
    lng         DECIMAL(10,7) DEFAULT NULL,
    is_default  TINYINT      NOT NULL DEFAULT 0 COMMENT '是否默认',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted     TINYINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户收货地址';

-- --------------------------------------------------------
-- 4. 订单主表
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_order (
    id               BIGINT        NOT NULL AUTO_INCREMENT,
    order_no         VARCHAR(32)   NOT NULL COMMENT '订单编号',
    user_id          BIGINT        NOT NULL COMMENT '下单用户',
    driver_id        BIGINT        DEFAULT NULL COMMENT '配送员ID',
    sender_name      VARCHAR(50)   NOT NULL COMMENT '寄件人',
    sender_phone     VARCHAR(20)   NOT NULL,
    sender_address   VARCHAR(300)  NOT NULL COMMENT '寄件地址',
    sender_lat       DECIMAL(10,7) DEFAULT NULL,
    sender_lng       DECIMAL(10,7) DEFAULT NULL,
    receiver_name    VARCHAR(50)   NOT NULL COMMENT '收件人',
    receiver_phone   VARCHAR(20)   NOT NULL,
    receiver_address VARCHAR(300)  NOT NULL COMMENT '收件地址',
    receiver_lat     DECIMAL(10,7) DEFAULT NULL,
    receiver_lng     DECIMAL(10,7) DEFAULT NULL,
    item_type        VARCHAR(50)   DEFAULT NULL COMMENT '物品类型',
    weight           DECIMAL(8,2)  DEFAULT NULL COMMENT '重量kg',
    volume           VARCHAR(50)   DEFAULT NULL COMMENT '尺寸描述',
    remark           VARCHAR(500)  DEFAULT NULL,
    distance_km      DECIMAL(8,2)  DEFAULT NULL COMMENT '距离km',
    price            DECIMAL(10,2) DEFAULT NULL COMMENT '运费',
    status           TINYINT       NOT NULL DEFAULT 0 COMMENT '0待支付 1待接单 2已接单 3取件中 4配送中 5已签收 6已取消 7异常',
    pay_status       TINYINT       NOT NULL DEFAULT 0 COMMENT '0未支付 1已支付',
    pay_time         DATETIME      DEFAULT NULL,
    pick_time        DATETIME      DEFAULT NULL COMMENT '取件时间',
    deliver_time     DATETIME      DEFAULT NULL COMMENT '预计送达',
    finish_time      DATETIME      DEFAULT NULL COMMENT '完成时间',
    cancel_reason    VARCHAR(200)  DEFAULT NULL,
    qr_code          VARCHAR(100)  DEFAULT NULL COMMENT '包裹二维码',
    create_time      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted          TINYINT       NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_no (order_no),
    KEY idx_user_id (user_id),
    KEY idx_driver_id (driver_id),
    KEY idx_status (status),
    KEY idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单主表';

-- --------------------------------------------------------
-- 5. 配送轨迹
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_order_track (
    id          BIGINT        NOT NULL AUTO_INCREMENT,
    order_id    BIGINT        NOT NULL COMMENT '订单ID',
    driver_id   BIGINT        DEFAULT NULL,
    lat         DECIMAL(10,7) DEFAULT NULL COMMENT '纬度',
    lng         DECIMAL(10,7) DEFAULT NULL COMMENT '经度',
    speed       DECIMAL(6,2)  DEFAULT NULL COMMENT '速度km/h',
    remark      VARCHAR(100)  DEFAULT NULL COMMENT '节点说明',
    track_time  DATETIME      NOT NULL COMMENT '上报时间',
    PRIMARY KEY (id),
    KEY idx_order_id (order_id),
    KEY idx_track_time (track_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='配送轨迹';

-- --------------------------------------------------------
-- 6. 仓库信息
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_warehouse (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    name        VARCHAR(100) NOT NULL COMMENT '仓库名称',
    address     VARCHAR(300) NOT NULL,
    lat         DECIMAL(10,7) DEFAULT NULL,
    lng         DECIMAL(10,7) DEFAULT NULL,
    capacity    INT          DEFAULT NULL COMMENT '容量(件)',
    manager     VARCHAR(50)  DEFAULT NULL COMMENT '负责人',
    phone       VARCHAR(20)  DEFAULT NULL,
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '0停用 1启用',
    type        TINYINT      NOT NULL DEFAULT 0 COMMENT '0普通仓 1冷藏仓 2大件仓 3医药仓',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted     TINYINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='仓库信息';


-- --------------------------------------------------------
-- 7. 库存记录
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_stock (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    warehouse_id BIGINT       NOT NULL,
    order_id     BIGINT       DEFAULT NULL,
    item_name    VARCHAR(100) DEFAULT NULL,
    quantity     INT          NOT NULL DEFAULT 1,
    status       TINYINT      NOT NULL DEFAULT 1 COMMENT '0已出库 1在库',
    in_time      DATETIME     DEFAULT NULL,
    out_time     DATETIME     DEFAULT NULL,
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_warehouse_id (warehouse_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='库存记录';

-- --------------------------------------------------------
-- 8. 出入库记录
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_inout_record (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    warehouse_id BIGINT       NOT NULL,
    order_id     BIGINT       DEFAULT NULL,
    type         TINYINT      NOT NULL COMMENT '0出库 1入库',
    operator     VARCHAR(50)  DEFAULT NULL,
    quantity     INT          NOT NULL DEFAULT 1,
    remark       VARCHAR(200) DEFAULT NULL,
    create_time  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_warehouse_id (warehouse_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='出入库记录';

-- --------------------------------------------------------
-- 9. 车辆信息
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_vehicle (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    plate_no    VARCHAR(20)  NOT NULL COMMENT '车牌号',
    type        VARCHAR(30)  DEFAULT NULL COMMENT '车辆类型',
    max_load    DECIMAL(8,2) DEFAULT NULL COMMENT '最大载重kg',
    status      TINYINT      NOT NULL DEFAULT 0 COMMENT '0空闲 1配送中 2维修中',
    remark      VARCHAR(200) DEFAULT NULL,
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted     TINYINT      NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_plate_no (plate_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='车辆信息';

-- --------------------------------------------------------
-- 10. 车辆配送员绑定
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_vehicle_driver (
    id         BIGINT   NOT NULL AUTO_INCREMENT,
    vehicle_id BIGINT   NOT NULL,
    driver_id  BIGINT   NOT NULL,
    bind_time  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    unbind_time DATETIME DEFAULT NULL,
    status     TINYINT  NOT NULL DEFAULT 1 COMMENT '0解绑 1绑定',
    PRIMARY KEY (id),
    UNIQUE KEY uk_vehicle_id (vehicle_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='车辆配送员绑定';

-- --------------------------------------------------------
-- 11. 派单规则配置
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_dispatch_rule (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    rule_name   VARCHAR(50)  NOT NULL,
    strategy    TINYINT      NOT NULL DEFAULT 0 COMMENT '0距离优先 1负载均衡 2混合策略',
    max_dist_km DECIMAL(8,2) NOT NULL DEFAULT 10.00,
    timeout_min INT          NOT NULL DEFAULT 5,
    retry_count INT          NOT NULL DEFAULT 3,
    is_active   TINYINT      NOT NULL DEFAULT 1,
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='派单规则';

-- --------------------------------------------------------
-- 12. 派单记录
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_dispatch_log (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    order_id    BIGINT       NOT NULL,
    driver_id   BIGINT       DEFAULT NULL,
    rule_id     BIGINT       DEFAULT NULL,
    strategy    TINYINT      DEFAULT NULL COMMENT '0距离 1负载 2AI',
    result      TINYINT      DEFAULT NULL COMMENT '0失败 1成功',
    fail_reason VARCHAR(200) DEFAULT NULL,
    ai_advice   TEXT         DEFAULT NULL,
    retry_times INT          NOT NULL DEFAULT 0,
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_order_id (order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='派单记录';

-- --------------------------------------------------------
-- 13. 异常上报
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_anomaly (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    order_id      BIGINT       NOT NULL,
    driver_id     BIGINT       NOT NULL,
    anomaly_type  VARCHAR(50)  NOT NULL COMMENT '异常类型',
    description   VARCHAR(500) DEFAULT NULL,
    images        VARCHAR(1000) DEFAULT NULL COMMENT '图片路径逗号分隔',
    status        TINYINT      NOT NULL DEFAULT 0 COMMENT '0待处理 1已处理',
    handle_result VARCHAR(500) DEFAULT NULL,
    ai_analysis   TEXT         DEFAULT NULL,
    handle_time   DATETIME     DEFAULT NULL,
    handler       VARCHAR(50)  DEFAULT NULL,
    create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_order_id (order_id),
    KEY idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='异常上报';

-- --------------------------------------------------------
-- 14. 消息通知
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_notification (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    user_id     BIGINT       NOT NULL,
    title       VARCHAR(100) NOT NULL,
    content     TEXT         NOT NULL,
    type        TINYINT      NOT NULL COMMENT '0订单通知 1异常预警 2系统公告',
    is_read     TINYINT      NOT NULL DEFAULT 0,
    related_id  BIGINT       DEFAULT NULL COMMENT '关联订单/异常ID',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_user_id (user_id),
    KEY idx_is_read (is_read)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='消息通知';

-- --------------------------------------------------------
-- 15. 用户评价
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_review (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    order_id    BIGINT       NOT NULL,
    user_id     BIGINT       NOT NULL,
    driver_id   BIGINT       NOT NULL,
    rating      TINYINT      NOT NULL COMMENT '1-5星',
    content     VARCHAR(500) DEFAULT NULL,
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_id (order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户评价';

-- --------------------------------------------------------
-- 系统公告表
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS t_announcement (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '公告ID',
    title       VARCHAR(100) NOT NULL COMMENT '公告标题',
    content     TEXT         NOT NULL COMMENT '公告内容',
    creator_id  BIGINT       DEFAULT NULL COMMENT '发布人用户ID',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted     TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (id),
    KEY idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统公告';

-- 初始数据请执行 test_data.sql
