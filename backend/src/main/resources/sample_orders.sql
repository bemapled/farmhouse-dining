-- ============================================================
-- 示例订单数据（供演示"我的订单/订单处理/厨房视图/数据统计"）
-- 状态覆盖：待确认、已确认、制作中、已完成（含今天和历史日期）
-- ============================================================
USE farmhouse_dining;

-- 1. 已完成（今天午市）— 土鸡炖蘑菇 x1 + 蒜蓉空心菜 x2 = 132
INSERT INTO `orders` (`order_no`, `user_id`, `dine_date`, `dine_time`, `guest_count`, `table_type`,
    `contact_name`, `contact_phone`, `total_amount`, `pay_amount`, `status`, `remark`,
    `create_time`, `confirm_time`, `complete_time`) VALUES
(CONCAT('NL', DATE_FORMAT(NOW(), '%Y%m%d'), '090001'), 3, CURDATE(), 'LUNCH', 4, 'HALL',
    '小叶', '13800000003', 132.00, 132.00, 'COMPLETED', '靠窗位置',
    DATE_SUB(NOW(), INTERVAL 4 HOUR), DATE_SUB(NOW(), INTERVAL 3 HOUR), DATE_SUB(NOW(), INTERVAL 2 HOUR));
SET @oid1 = LAST_INSERT_ID();
INSERT INTO `order_item` (`order_id`, `dish_id`, `name`, `price`, `quantity`, `subtotal`, `remark`) VALUES
(@oid1, 1, '土鸡炖蘑菇', 88.00, 1, 88.00, '少放盐'),
(@oid1, 5, '蒜蓉空心菜', 22.00, 2, 44.00, NULL);

-- 2. 已完成（3 天前晚市）— 烤鱼 x1 + 手工馒头 x2 = 102
INSERT INTO `orders` (`order_no`, `user_id`, `dine_date`, `dine_time`, `guest_count`, `table_type`,
    `contact_name`, `contact_phone`, `total_amount`, `pay_amount`, `status`, `remark`,
    `create_time`, `confirm_time`, `complete_time`) VALUES
(CONCAT('NL', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 3 DAY), '%Y%m%d'), '180002'), 3,
    DATE_SUB(CURDATE(), INTERVAL 3 DAY), 'DINNER', 3, 'OUTDOOR',
    '小叶', '13800000003', 102.00, 102.00, 'COMPLETED', NULL,
    DATE_SUB(NOW(), INTERVAL 3 DAY), DATE_SUB(NOW(), INTERVAL 3 DAY) + INTERVAL 20 MINUTE,
    DATE_SUB(NOW(), INTERVAL 3 DAY) + INTERVAL 1 HOUR);
SET @oid2 = LAST_INSERT_ID();
INSERT INTO `order_item` (`order_id`, `dish_id`, `name`, `price`, `quantity`, `subtotal`, `remark`) VALUES
(@oid2, 7, '烤鱼', 78.00, 1, 78.00, '中辣'),
(@oid2, 8, '手工馒头', 12.00, 2, 24.00, NULL);

-- 3. 已完成（8 天前午市）— 烤羊排 x1 + 番茄蛋花汤 x2 = 164
INSERT INTO `orders` (`order_no`, `user_id`, `dine_date`, `dine_time`, `guest_count`, `table_type`,
    `contact_name`, `contact_phone`, `total_amount`, `pay_amount`, `status`, `remark`,
    `create_time`, `confirm_time`, `complete_time`) VALUES
(CONCAT('NL', DATE_FORMAT(DATE_SUB(CURDATE(), INTERVAL 8 DAY), '%Y%m%d'), '120003'), 3,
    DATE_SUB(CURDATE(), INTERVAL 8 DAY), 'LUNCH', 5, 'PRIVATE_ROOM',
    '小叶', '13800000003', 164.00, 164.00, 'COMPLETED', '包间，有老人',
    DATE_SUB(NOW(), INTERVAL 8 DAY), DATE_SUB(NOW(), INTERVAL 8 DAY) + INTERVAL 15 MINUTE,
    DATE_SUB(NOW(), INTERVAL 8 DAY) + INTERVAL 50 MINUTE);
SET @oid3 = LAST_INSERT_ID();
INSERT INTO `order_item` (`order_id`, `dish_id`, `name`, `price`, `quantity`, `subtotal`, `remark`) VALUES
(@oid3, 6, '烤羊排', 128.00, 1, 128.00, NULL),
(@oid3, 9, '番茄蛋花汤', 18.00, 2, 36.00, NULL);

-- 4. 制作中（今天晚市）— 柴火地锅鸡 x1 + 香椿炒鸡蛋 x1 = 126
INSERT INTO `orders` (`order_no`, `user_id`, `dine_date`, `dine_time`, `guest_count`, `table_type`,
    `contact_name`, `contact_phone`, `total_amount`, `pay_amount`, `status`, `remark`,
    `create_time`, `confirm_time`) VALUES
(CONCAT('NL', DATE_FORMAT(NOW(), '%Y%m%d'), '140004'), 3, CURDATE(), 'DINNER', 6, 'PRIVATE_ROOM',
    '小叶', '13800000003', 126.00, 126.00, 'COOKING', '锅边饼多贴两个',
    DATE_SUB(NOW(), INTERVAL 40 MINUTE), DATE_SUB(NOW(), INTERVAL 30 MINUTE));
SET @oid4 = LAST_INSERT_ID();
INSERT INTO `order_item` (`order_id`, `dish_id`, `name`, `price`, `quantity`, `subtotal`, `remark`) VALUES
(@oid4, 3, '柴火地锅鸡', 98.00, 1, 98.00, NULL),
(@oid4, 4, '香椿炒鸡蛋', 28.00, 1, 28.00, NULL);

-- 5. 已确认（今天晚市）— 农家小炒肉 x2 = 96
INSERT INTO `orders` (`order_no`, `user_id`, `dine_date`, `dine_time`, `guest_count`, `table_type`,
    `contact_name`, `contact_phone`, `total_amount`, `pay_amount`, `status`, `remark`,
    `create_time`, `confirm_time`) VALUES
(CONCAT('NL', DATE_FORMAT(NOW(), '%Y%m%d'), '150005'), 3, CURDATE(), 'DINNER', 2, 'HALL',
    '小叶', '13800000003', 96.00, 96.00, 'CONFIRMED', NULL,
    DATE_SUB(NOW(), INTERVAL 20 MINUTE), DATE_SUB(NOW(), INTERVAL 10 MINUTE));
SET @oid5 = LAST_INSERT_ID();
INSERT INTO `order_item` (`order_id`, `dish_id`, `name`, `price`, `quantity`, `subtotal`, `remark`) VALUES
(@oid5, 2, '农家小炒肉', 48.00, 2, 96.00, '一份少辣');

-- 6. 待确认（明天午市）— 番茄蛋花汤 x1 + 手工馒头 x1 = 30
INSERT INTO `orders` (`order_no`, `user_id`, `dine_date`, `dine_time`, `guest_count`, `table_type`,
    `contact_name`, `contact_phone`, `total_amount`, `pay_amount`, `status`, `remark`,
    `create_time`) VALUES
(CONCAT('NL', DATE_FORMAT(NOW(), '%Y%m%d'), '160006'), 3, DATE_ADD(CURDATE(), INTERVAL 1 DAY), 'LUNCH', 2, 'OUTDOOR',
    '小叶', '13800000003', 30.00, 30.00, 'PENDING_CONFIRM', NULL,
    DATE_SUB(NOW(), INTERVAL 5 MINUTE));
SET @oid6 = LAST_INSERT_ID();
INSERT INTO `order_item` (`order_id`, `dish_id`, `name`, `price`, `quantity`, `subtotal`, `remark`) VALUES
(@oid6, 9, '番茄蛋花汤', 18.00, 1, 18.00, NULL),
(@oid6, 8, '手工馒头', 12.00, 1, 12.00, NULL);

SELECT o.id, o.order_no, o.status, o.total_amount, o.create_time FROM orders o ORDER BY o.id;
