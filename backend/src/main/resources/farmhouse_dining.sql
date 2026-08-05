-- ============================================================
-- farmhouse_dining.sql — 农家乐订餐管理系统数据库初始化脚本
-- ============================================================
-- 说明：
--   1. 创建数据库 farmhouse_dining
--   2. 创建全部 6 张核心业务表
--   3. 插入初始管理员账号和测试数据
--   4. 在 IDEA 中直接运行此脚本即可完成数据库初始化
-- ============================================================

-- 创建数据库（如已存在则跳过）
CREATE DATABASE IF NOT EXISTS farmhouse_dining
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE farmhouse_dining;

-- ============================================================
-- 1. 用户表 (user)
-- ============================================================
DROP TABLE IF EXISTS `user`;
CREATE TABLE `user` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    `phone` VARCHAR(11) NOT NULL COMMENT '手机号',
    `password` VARCHAR(64) NOT NULL COMMENT '密码（MD5加密）',
    `name` VARCHAR(32) DEFAULT NULL COMMENT '昵称',
    `role` VARCHAR(16) NOT NULL DEFAULT 'CUSTOMER' COMMENT '角色：CUSTOMER/STAFF/ADMIN',
    `avatar` VARCHAR(255) DEFAULT NULL COMMENT '头像URL',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1启用 0禁用',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_phone` (`phone`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- ============================================================
-- 2. 菜品分类表 (dish_category)
-- ============================================================
DROP TABLE IF EXISTS `dish_category`;
CREATE TABLE `dish_category` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '分类ID',
    `name` VARCHAR(32) NOT NULL COMMENT '分类名称',
    `sort` INT NOT NULL DEFAULT 99 COMMENT '排序号',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1启用 0禁用',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='菜品分类表';

-- ============================================================
-- 3. 菜品表 (dish)
-- ============================================================
DROP TABLE IF EXISTS `dish`;
CREATE TABLE `dish` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '菜品ID',
    `name` VARCHAR(64) NOT NULL COMMENT '菜品名称',
    `category_id` BIGINT NOT NULL COMMENT '分类ID',
    `price` DECIMAL(10,2) NOT NULL COMMENT '价格（元）',
    `image` VARCHAR(255) DEFAULT NULL COMMENT '图片URL',
    `description` VARCHAR(512) DEFAULT NULL COMMENT '菜品描述',
    `spicy_level` TINYINT DEFAULT 0 COMMENT '辣度：0不辣 1微辣 2中辣 3特辣',
    `serving_size` VARCHAR(32) DEFAULT NULL COMMENT '适宜人数',
    `is_seasonal` TINYINT DEFAULT 0 COMMENT '是否时令：1是 0否',
    `seasonal_note` VARCHAR(64) DEFAULT NULL COMMENT '时令说明',
    `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1上架 0下架',
    `sales_count` INT NOT NULL DEFAULT 0 COMMENT '累计销量',
    `is_deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除：1已删除 0正常',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_name` (`name`),
    KEY `idx_category` (`category_id`),
    KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='菜品表';

-- ============================================================
-- 4. 菜品食材关联表 (dish_ingredient)
-- ============================================================
DROP TABLE IF EXISTS `dish_ingredient`;
CREATE TABLE `dish_ingredient` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '关联ID',
    `dish_id` BIGINT NOT NULL COMMENT '菜品ID',
    `ingredient_name` VARCHAR(32) NOT NULL COMMENT '食材名称',
    `quantity` DECIMAL(10,2) NOT NULL COMMENT '用量',
    `unit` VARCHAR(8) NOT NULL COMMENT '单位（斤/个/瓶等）',
    PRIMARY KEY (`id`),
    KEY `idx_dish` (`dish_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='菜品食材关联表';

-- ============================================================
-- 5. 订单表 (orders)
-- ============================================================
DROP TABLE IF EXISTS `orders`;
CREATE TABLE `orders` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '订单ID',
    `order_no` VARCHAR(32) NOT NULL COMMENT '订单号（格式：NL+年月日时分秒+序号）',
    `user_id` BIGINT NOT NULL COMMENT '下单用户ID',
    `dine_date` DATE NOT NULL COMMENT '就餐日期',
    `dine_time` VARCHAR(16) NOT NULL COMMENT '就餐时段：LUNCH/DINNER',
    `guest_count` INT NOT NULL COMMENT '就餐人数',
    `table_type` VARCHAR(32) NOT NULL COMMENT '桌位类型：PRIVATE_ROOM/HALL/OUTDOOR',
    `contact_name` VARCHAR(32) NOT NULL COMMENT '联系人姓名',
    `contact_phone` VARCHAR(11) NOT NULL COMMENT '联系人手机号',
    `total_amount` DECIMAL(10,2) NOT NULL COMMENT '订单总金额',
    `pay_amount` DECIMAL(10,2) NOT NULL COMMENT '实付金额',
    `status` VARCHAR(32) NOT NULL DEFAULT 'PENDING_CONFIRM' COMMENT '订单状态：PENDING_CONFIRM/CONFIRMED/COOKING/COMPLETED/CANCELLED',
    `remark` VARCHAR(255) DEFAULT NULL COMMENT '订单备注',
    `cancel_reason` VARCHAR(255) DEFAULT NULL COMMENT '取消原因',
    `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `confirm_time` DATETIME DEFAULT NULL COMMENT '确认时间',
    `complete_time` DATETIME DEFAULT NULL COMMENT '完成时间',
    `cancel_time` DATETIME DEFAULT NULL COMMENT '取消时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_order_no` (`order_no`),
    KEY `idx_user` (`user_id`),
    KEY `idx_status` (`status`),
    KEY `idx_date` (`dine_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单表';

-- ============================================================
-- 6. 订单明细表 (order_item)
-- ============================================================
DROP TABLE IF EXISTS `order_item`;
CREATE TABLE `order_item` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '明细ID',
    `order_id` BIGINT NOT NULL COMMENT '订单ID',
    `dish_id` BIGINT NOT NULL COMMENT '菜品ID',
    `name` VARCHAR(64) NOT NULL COMMENT '菜品名称（下单时快照）',
    `price` DECIMAL(10,2) NOT NULL COMMENT '下单时单价（快照）',
    `quantity` INT NOT NULL COMMENT '数量',
    `subtotal` DECIMAL(10,2) NOT NULL COMMENT '小计',
    `remark` VARCHAR(255) DEFAULT NULL COMMENT '单菜品备注',
    PRIMARY KEY (`id`),
    KEY `idx_order` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单明细表';

-- ============================================================
-- 初始数据
-- ============================================================

-- 管理员账号（密码 123456 的 MD5 值：e10adc3949ba59abbe56e057f20f883e）
INSERT INTO `user` (`phone`, `password`, `name`, `role`) VALUES
('13800000001', 'e10adc3949ba59abbe56e057f20f883e', '管理员', 'ADMIN'),
('13800000002', 'e10adc3949ba59abbe56e057f20f883e', '前台小王', 'STAFF'),
('13800000003', 'e10adc3949ba59abbe56e057f20f883e', '顾客小叶', 'CUSTOMER');

-- 菜品分类
INSERT INTO `dish_category` (`name`, `sort`) VALUES
('招牌农家菜', 1),
('时令蔬菜', 2),
('农家烧烤', 3),
('汤羹主食', 4);

-- 菜品（用于演示）
INSERT INTO `dish` (`name`, `category_id`, `price`, `image`, `description`, `spicy_level`, `serving_size`, `is_seasonal`, `seasonal_note`, `sales_count`) VALUES
('土鸡炖蘑菇', 1, 88.00, '/images/dishes/demo1.jpg', '散养土鸡配野生榛蘑，柴火慢炖3小时，汤鲜肉烂', 1, '4-6人份', 0, NULL, 326),
('农家小炒肉', 1, 48.00, '/images/dishes/demo2.jpg', '选用本地五花肉配青红椒爆炒，香辣下饭', 2, '2-3人份', 0, NULL, 258),
('柴火地锅鸡', 1, 98.00, '/images/dishes/demo3.jpg', '整只土鸡柴火炖制，锅边贴饼，一锅两吃', 1, '4-6人份', 0, NULL, 189),
('香椿炒鸡蛋', 2, 28.00, '/images/dishes/demo4.jpg', '春季头茬香椿芽配土鸡蛋，鲜嫩可口', 0, '2-3人份', 1, '春季限定', 142),
('蒜蓉空心菜', 2, 22.00, '/images/dishes/demo5.jpg', '自家菜园现摘空心菜，蒜蓉爆炒', 0, '2-3人份', 0, NULL, 215),
('烤羊排', 3, 128.00, '/images/dishes/demo6.jpg', '内蒙草原羊排，秘制腌料炭火慢烤', 2, '3-4人份', 0, NULL, 98),
('烤鱼', 3, 78.00, '/images/dishes/demo7.jpg', '水库活鱼现杀现烤，配以十种香料', 3, '3-4人份', 0, NULL, 176),
('手工馒头', 4, 12.00, '/images/dishes/demo8.jpg', '老面发酵手工揉制，麦香浓郁', 0, '一份6个', 0, NULL, 412),
('番茄蛋花汤', 4, 18.00, '/images/dishes/demo9.jpg', '土鸡蛋配现摘番茄，酸甜爽口', 0, '4-6人份', 0, NULL, 335);

-- 菜品食材关联
INSERT INTO `dish_ingredient` (`dish_id`, `ingredient_name`, `quantity`, `unit`) VALUES
(1, '散养土鸡', 1.5, '斤'),
(1, '野生榛蘑', 0.5, '斤'),
(2, '五花肉', 0.8, '斤'),
(2, '青红椒', 0.3, '斤'),
(3, '土鸡', 2.0, '斤'),
(4, '香椿芽', 0.5, '斤'),
(4, '土鸡蛋', 4.0, '个');
