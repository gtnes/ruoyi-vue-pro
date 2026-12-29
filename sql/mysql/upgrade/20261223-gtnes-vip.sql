# 自用SQL******** 本文件全部为自用新增 SQL，非官方脚本
-- ================================================================
-- 会员通用功能（套餐 / 会员订单 / 会员权益）迁移脚本
-- 配套后端：yudao-module-pay/.../gtnes/
-- 配套前端：管理后台 src/views/infra/gtnes/vipPackage/index.vue、src/views/infra/gtnes/vipMember/index.vue
--           （会员开通/支付流水经「会员管理」操作列「订单」按钮弹窗查看，无独立页面）
--           桌面端 src/components/member/memberApi.js（category=Documentlayout）
-- 幂等：表使用 CREATE TABLE IF NOT EXISTS，数据使用 NOT EXISTS 判断
-- ================================================================

-- ---------------------------------------------------------------
-- 1. 表结构
-- ---------------------------------------------------------------

CREATE TABLE IF NOT EXISTS `infra_gtnes_vip_package` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `name` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '套餐名称',
  `category` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'Documentlayout' COMMENT '分类（对应客户端标识）',
  `price` int NOT NULL COMMENT '价格，单位：分',
  `quota` int NOT NULL DEFAULT -1 COMMENT '可用次数；-1 表示不限次数',
  `valid_days` int NOT NULL DEFAULT -1 COMMENT '有效天数；-1 表示长期有效',
  `description` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '权益描述',
  `recommended` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否推荐',
  `sort` int NOT NULL DEFAULT 0 COMMENT '排序，越小越靠前',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '开启状态：0=开启，1=禁用',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '会员套餐表';

CREATE TABLE IF NOT EXISTS `infra_gtnes_vip_order` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `merchant_order_id` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '商户订单编号',
  `device_fingerprint` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '设备指纹',
  `app_name` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '软件名称',
  `app_type` int NULL DEFAULT NULL COMMENT '软件类别',
  `package_id` bigint NOT NULL COMMENT '套餐编号',
  `package_name` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '套餐名称快照',
  `price` int NOT NULL COMMENT '支付金额，单位：分',
  `quota` int NOT NULL DEFAULT -1 COMMENT '可用次数快照；-1 表示不限次数',
  `valid_days` int NOT NULL DEFAULT -1 COMMENT '有效天数快照；-1 表示长期有效',
  `pay_order_id` bigint NULL DEFAULT NULL COMMENT '支付单编号，对应 pay_order.id；支付状态/支付时间实时关联该表获取',
  `refund_order_id` bigint NULL DEFAULT NULL COMMENT '支付退款单编号，对应 pay_refund.id；非空表示已发起退款，退款时间/金额实时关联该表获取',
  `activate_time` datetime NULL DEFAULT NULL COMMENT '会员激活时间；NULL 表示尚未激活（会员开通幂等标记，按订单维度原子置位）',
  `expire_time` datetime NULL DEFAULT NULL COMMENT '订单过期时间',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_vip_merchant_order_id` (`merchant_order_id`),
  INDEX `idx_vip_order_device_fingerprint` (`device_fingerprint`)
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '会员订单表';
-- 【2026-12-28 改造】支付状态唯一事实来源为 pay_order / pay_refund，本表不再冗余
--   status / pay_time / refund_time / refund_price / pay_channel 列，
--   展示与判断通过 pay_order_id / refund_order_id 实时关联获取，
--   彻底避免「支付订单已退款、会员订单仍显示支付成功」的两层状态不一致。
-- 恢复方式：还原上表被去除的列（status/pay_time/refund_time/refund_price/pay_channel），
--   并还原 GtnesVipServiceImpl / GtnesVipOrderDO 中对应字段的写回逻辑（均有注释标记）。

CREATE TABLE IF NOT EXISTS `infra_gtnes_vip_member` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `device_fingerprint` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '设备指纹',
  `app_name` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '软件名称',
  `app_type` int NULL DEFAULT NULL COMMENT '软件类别',
  `package_id` bigint NOT NULL COMMENT '套餐编号',
  `package_name` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '套餐名称',
  `total_quota` int NOT NULL DEFAULT -1 COMMENT '总次数；-1 表示不限次数',
  `used_quota` int NOT NULL DEFAULT 0 COMMENT '已用次数',
  `quota_version` int NOT NULL DEFAULT 0 COMMENT '次数版本号；后台手动补次/重置时 +1，客户端据此以云端为准覆盖本地计数',
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '备注（管理后台维护，仅后台可见）',
  `expire_time` datetime NULL DEFAULT NULL COMMENT '会员到期时间',
  `pay_order_id` bigint NULL DEFAULT NULL COMMENT '最近一次开通的支付单编号',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_vip_member_device_app` (`device_fingerprint`, `app_name`)
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '会员权益表';

-- 兼容已建表：会员唯一索引从"仅设备指纹"改为"设备指纹 + 软件名称"（幂等）
-- 会员身份调整为 设备指纹 + 软件名称：同一设备不同软件各自独立开通会员，互不影响
SET @vip_member_old_index_exists := (
  SELECT COUNT(1)
  FROM `information_schema`.`STATISTICS`
  WHERE `TABLE_SCHEMA` = DATABASE()
    AND `TABLE_NAME` = 'infra_gtnes_vip_member'
    AND `INDEX_NAME` = 'uk_vip_member_device_fingerprint'
);
SET @vip_member_drop_old_index_sql := IF(
  @vip_member_old_index_exists > 0,
  'ALTER TABLE `infra_gtnes_vip_member` DROP INDEX `uk_vip_member_device_fingerprint`',
  'SELECT 1'
);
PREPARE vip_member_drop_old_index_stmt FROM @vip_member_drop_old_index_sql;
EXECUTE vip_member_drop_old_index_stmt;
DEALLOCATE PREPARE vip_member_drop_old_index_stmt;

SET @vip_member_new_index_exists := (
  SELECT COUNT(DISTINCT `INDEX_NAME`)
  FROM `information_schema`.`STATISTICS`
  WHERE `TABLE_SCHEMA` = DATABASE()
    AND `TABLE_NAME` = 'infra_gtnes_vip_member'
    AND `INDEX_NAME` = 'uk_vip_member_device_app'
);
SET @vip_member_add_new_index_sql := IF(
  @vip_member_new_index_exists = 0,
  'ALTER TABLE `infra_gtnes_vip_member` ADD UNIQUE INDEX `uk_vip_member_device_app` (`device_fingerprint`, `app_name`)',
  'SELECT 1'
);
PREPARE vip_member_add_new_index_stmt FROM @vip_member_add_new_index_sql;
EXECUTE vip_member_add_new_index_stmt;
DEALLOCATE PREPARE vip_member_add_new_index_stmt;

-- 兼容已建表：补齐 category 字段（幂等，若此前已单独执行过分类升级脚本则会跳过）
SET @vip_category_exists := (
  SELECT COUNT(1)
  FROM `information_schema`.`COLUMNS`
  WHERE `TABLE_SCHEMA` = DATABASE()
    AND `TABLE_NAME` = 'infra_gtnes_vip_package'
    AND `COLUMN_NAME` = 'category'
);
SET @vip_add_category_sql := IF(
  @vip_category_exists = 0,
  'ALTER TABLE `infra_gtnes_vip_package` ADD COLUMN `category` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT ''Documentlayout'' COMMENT ''分类（对应客户端标识）'' AFTER `name`',
  'SELECT 1'
);
PREPARE vip_add_category_stmt FROM @vip_add_category_sql;
EXECUTE vip_add_category_stmt;
DEALLOCATE PREPARE vip_add_category_stmt;

-- 兼容已建表：补齐 quota_version 字段（幂等）
SET @vip_quota_version_exists := (
  SELECT COUNT(1)
  FROM `information_schema`.`COLUMNS`
  WHERE `TABLE_SCHEMA` = DATABASE()
    AND `TABLE_NAME` = 'infra_gtnes_vip_member'
    AND `COLUMN_NAME` = 'quota_version'
);
SET @vip_add_quota_version_sql := IF(
  @vip_quota_version_exists = 0,
  'ALTER TABLE `infra_gtnes_vip_member` ADD COLUMN `quota_version` int NOT NULL DEFAULT 0 COMMENT ''次数版本号；后台手动补次/重置时 +1，客户端据此以云端为准覆盖本地计数'' AFTER `used_quota`',
  'SELECT 1'
);
PREPARE vip_add_quota_version_stmt FROM @vip_add_quota_version_sql;
EXECUTE vip_add_quota_version_stmt;
DEALLOCATE PREPARE vip_add_quota_version_stmt;

-- 兼容已建表：补齐 remark 字段（幂等；管理后台会员管理维护的备注）
SET @vip_member_remark_exists := (
  SELECT COUNT(1)
  FROM `information_schema`.`COLUMNS`
  WHERE `TABLE_SCHEMA` = DATABASE()
    AND `TABLE_NAME` = 'infra_gtnes_vip_member'
    AND `COLUMN_NAME` = 'remark'
);
SET @vip_add_member_remark_sql := IF(
  @vip_member_remark_exists = 0,
  'ALTER TABLE `infra_gtnes_vip_member` ADD COLUMN `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '''' COMMENT ''备注（管理后台维护，仅后台可见）'' AFTER `quota_version`',
  'SELECT 1'
);
PREPARE vip_add_member_remark_stmt FROM @vip_add_member_remark_sql;
EXECUTE vip_add_member_remark_stmt;
DEALLOCATE PREPARE vip_add_member_remark_stmt;

-- 【2026-12-29 修复】兼容已建表：补齐 activate_time 字段（幂等）
-- 会员开通幂等标记从"会员记录 pay_order_id 编号比大小"改为"按订单维度原子置位 activate_time"：
-- 原守卫依赖 pay_order.id 全局单调递增，支付单表数据被清空/回档导致编号回退时，
-- 新支付会被误判为旧订单回调重放而跳过开通（钱已付、会员未开通）。
-- 存量行 activate_time 保持 NULL：已支付未激活的订单在下次状态查询/回调时自动补激活（次数叠加逻辑生效）。
SET @vip_order_activate_time_exists := (
  SELECT COUNT(1)
  FROM `information_schema`.`COLUMNS`
  WHERE `TABLE_SCHEMA` = DATABASE()
    AND `TABLE_NAME` = 'infra_gtnes_vip_order'
    AND `COLUMN_NAME` = 'activate_time'
);
SET @vip_add_activate_time_sql := IF(
  @vip_order_activate_time_exists = 0,
  'ALTER TABLE `infra_gtnes_vip_order` ADD COLUMN `activate_time` datetime NULL DEFAULT NULL COMMENT ''会员激活时间；NULL 表示尚未激活（会员开通幂等标记，按订单维度原子置位）'' AFTER `refund_order_id`',
  'SELECT 1'
);
PREPARE vip_add_activate_time_stmt FROM @vip_add_activate_time_sql;
EXECUTE vip_add_activate_time_stmt;
DEALLOCATE PREPARE vip_add_activate_time_stmt;

-- 【已停用 2026-12-28】退款三字段兼容块：会员订单表改造后不再有 refund_price/refund_time 列
-- （退款时间/金额实时关联 pay_refund 获取），执行此块会导致新旧结构不一致。
-- 恢复方式：还原 GtnesVipOrderDO 冗余字段与 Service 写回逻辑后，取消本块注释
-- SET @vip_refund_col_exists := (
--   SELECT COUNT(1)
--   FROM `information_schema`.`COLUMNS`
--   WHERE `TABLE_SCHEMA` = DATABASE()
--     AND `TABLE_NAME` = 'infra_gtnes_vip_order'
--     AND `COLUMN_NAME` = 'refund_order_id'
-- );
-- SET @vip_add_refund_sql := IF(
--   @vip_refund_col_exists = 0,
--   'ALTER TABLE `infra_gtnes_vip_order` ADD COLUMN `refund_order_id` bigint NULL DEFAULT NULL COMMENT ''支付退款单编号，对应 pay_refund.id；非空表示已发起退款'' AFTER `pay_order_id`, ADD COLUMN `refund_price` int NULL DEFAULT NULL COMMENT ''退款金额，单位：分'' AFTER `refund_order_id`, ADD COLUMN `refund_time` datetime NULL DEFAULT NULL COMMENT ''退款成功时间'' AFTER `refund_price`',
--   'SELECT 1'
-- );
-- PREPARE vip_add_refund_stmt FROM @vip_add_refund_sql;
-- EXECUTE vip_add_refund_stmt;
-- DEALLOCATE PREPARE vip_add_refund_stmt;

-- ---------------------------------------------------------------
-- 2. 初始套餐（可在管理后台「PC软件管理 -> 会员套餐」随时调整价格/次数/有效期）
-- ---------------------------------------------------------------

INSERT INTO `infra_gtnes_vip_package`
  (`name`, `category`, `price`, `quota`, `valid_days`, `description`, `recommended`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`)
SELECT '标准版', 'Documentlayout', 990, 3, 7, '适合轻度使用：3 次使用 · 7 天有效', b'0', 1, 0, '1', NOW(), '1', NOW(), b'0', 1
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `infra_gtnes_vip_package` WHERE `name` = '标准版' AND `deleted` = b'0');

INSERT INTO `infra_gtnes_vip_package`
  (`name`, `category`, `price`, `quota`, `valid_days`, `description`, `recommended`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`)
SELECT '企业版', 'Documentlayout', 59900, 1200, 365, '适合高频使用：约 1200 次使用 · 1 年有效', b'1', 2, 0, '1', NOW(), '1', NOW(), b'0', 1
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `infra_gtnes_vip_package` WHERE `name` = '企业版' AND `deleted` = b'0');

-- ---------------------------------------------------------------
-- 3. 菜单与按钮权限（「会员套餐」「会员管理」归入「PC软件管理」目录，位于版本管理、软件使用记录之后）
--    目录处理：若已存在「软件管理」目录（20261219-software-manage.sql 创建）则先改名为「PC软件管理」；
--    若目录不存在则新建，保证本脚本独立可执行。
-- ---------------------------------------------------------------

-- 3.1 目录「软件管理」→「PC软件管理」（已改名时影响 0 行，幂等）
UPDATE `system_menu`
SET `name` = 'PC软件管理', `updater` = '1', `update_time` = NOW()
WHERE `name` = '软件管理'
  AND `type` = 1
  AND `deleted` = b'0';

-- 3.2 取目录编号；不存在时新建（挂「基础设施」下，兼容未执行过 20261219 脚本的库）
SET @pc_software_dir_id := (
  SELECT `id` FROM `system_menu`
  WHERE `name` = 'PC软件管理' AND `type` = 1 AND `deleted` = b'0'
  ORDER BY `id` LIMIT 1
);

INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 'PC软件管理', '', 1, 30, 2, 'software', 'ep:box', NULL, NULL, 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE @pc_software_dir_id IS NULL
  AND NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `name` = 'PC软件管理' AND `type` = 1 AND `deleted` = b'0');

SET @pc_software_dir_id := (
  SELECT `id` FROM `system_menu`
  WHERE `name` = 'PC软件管理' AND `type` = 1 AND `deleted` = b'0'
  ORDER BY `id` LIMIT 1
);

-- 3.3 会员套餐（查看与维护套餐），按钮权限挂菜单下（幂等，按权限标识判断）
INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT '会员套餐', 'pay:vip-package:query', 2, 3, @pc_software_dir_id,
       'vip-package', 'ep:coin', 'infra/gtnes/vipPackage/index', 'VipPackage', 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE @pc_software_dir_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `permission` = 'pay:vip-package:query' AND `deleted` = b'0');

-- 已插入过旧路径（pay/vipPackage/index）的存量行，统一修正为新前端路径（幂等）
UPDATE `system_menu`
SET `component` = 'infra/gtnes/vipPackage/index', `updater` = '1', `update_time` = NOW()
WHERE `permission` = 'pay:vip-package:query'
  AND `type` = 2
  AND `deleted` = b'0'
  AND `component` = 'pay/vipPackage/index';

INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT '会员套餐新增/编辑', 'pay:vip-package:save', 3, 1,
       (SELECT `id` FROM `system_menu` WHERE `permission` = 'pay:vip-package:query' AND `deleted` = b'0' ORDER BY `id` DESC LIMIT 1),
       '', '#', NULL, NULL, 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `permission` = 'pay:vip-package:save' AND `deleted` = b'0');

INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT '会员套餐删除', 'pay:vip-package:delete', 3, 2,
       (SELECT `id` FROM `system_menu` WHERE `permission` = 'pay:vip-package:query' AND `deleted` = b'0' ORDER BY `id` DESC LIMIT 1),
       '', '#', NULL, NULL, 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `permission` = 'pay:vip-package:delete' AND `deleted` = b'0');

-- 3.4 会员管理（查看会员次数、手动补次/重置），按钮权限挂菜单下（幂等，按权限标识判断）
INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT '会员管理', 'pay:vip-member:query', 2, 4, @pc_software_dir_id,
       'vip-member', 'ep:user', 'infra/gtnes/vipMember/index', 'VipMember', 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE @pc_software_dir_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `permission` = 'pay:vip-member:query' AND `deleted` = b'0');

-- 已插入过旧路径（pay/vipMember/index）的存量行，统一修正为新前端路径（幂等）
UPDATE `system_menu`
SET `component` = 'infra/gtnes/vipMember/index', `updater` = '1', `update_time` = NOW()
WHERE `permission` = 'pay:vip-member:query'
  AND `type` = 2
  AND `deleted` = b'0'
  AND `component` = 'pay/vipMember/index';

INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT '会员次数调整', 'pay:vip-member:update', 3, 1,
       (SELECT `id` FROM `system_menu` WHERE `permission` = 'pay:vip-member:query' AND `deleted` = b'0' ORDER BY `id` DESC LIMIT 1),
       '', '#', NULL, NULL, 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `permission` = 'pay:vip-member:update' AND `deleted` = b'0');

-- 说明：会员开通/支付流水不设独立菜单，通过「会员管理」列表操作列的「订单」按钮弹窗查看
-- （接口：GET /pay/vip/admin/order-records、/pay/vip/admin/order-records/statistics）。

-- 「会员管理」下新增「会员订单查看」按钮权限（订单弹窗的 query 权限，幂等）
INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT '会员订单查看', 'pay:vip-order:query', 3, 2,
       (SELECT `id` FROM `system_menu` WHERE `permission` = 'pay:vip-member:query' AND `deleted` = b'0' ORDER BY `id` DESC LIMIT 1),
       '', '#', NULL, NULL, 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `permission` = 'pay:vip-order:query' AND `deleted` = b'0');

-- 「会员管理」下新增「会员订单退款」按钮权限（订单弹窗内退款按钮，幂等）
INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT '会员订单退款', 'pay:vip-order:refund', 3, 3,
       (SELECT `id` FROM `system_menu` WHERE `permission` = 'pay:vip-member:query' AND `deleted` = b'0' ORDER BY `id` DESC LIMIT 1),
       '', '#', NULL, NULL, 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `permission` = 'pay:vip-order:refund' AND `deleted` = b'0');

-- ---------------------------------------------------------------
-- 4. 支付应用配置提示（请在管理后台「支付管理 -> 应用信息」操作，不要用 demo）
--    新建/共用应用标识：PaySoftware（与后端 PayProperties.vipPayAppKey 默认值一致）
--      支付结果的回调地址：https://<你的域名>/admin-api/pay/vip/pay-notify
--      退款结果的回调地址：https://<你的域名>/admin-api/pay/vip/refund-notify
--    并给该应用配置「微信配置 -> 原生(Native)」的商户号与证书/密钥。
--    退款闭环：需在支付应用的「退款回调地址」配置
--      https://<你的域名>/admin-api/pay/vip/refund-notify
--    生产环境 yudao.pay.order-notify-url 需指向公网可访问的
--    https://<你的域名>/admin-api/pay/notify/order
-- ---------------------------------------------------------------
