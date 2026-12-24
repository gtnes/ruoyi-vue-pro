# 自用SQL******** 本文件全部为自用新增 SQL，非官方脚本
-- ================================================================
-- 会员通用功能（套餐 / 会员订单 / 会员权益）迁移脚本
-- 配套后端：yudao-module-pay/.../gtnes/
-- 配套前端：管理后台 src/views/pay/vipPackage/index.vue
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
  `pay_order_id` bigint NULL DEFAULT NULL COMMENT '支付单编号，对应 pay_order.id',
  `pay_channel` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT 'wx_native' COMMENT '支付渠道编码',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '订单状态：0=待支付，10=已支付，20=已退款，30=已关闭',
  `pay_time` datetime NULL DEFAULT NULL COMMENT '支付成功时间',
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

CREATE TABLE IF NOT EXISTS `infra_gtnes_vip_member` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `device_fingerprint` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '设备指纹',
  `app_name` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '软件名称',
  `app_type` int NULL DEFAULT NULL COMMENT '软件类别',
  `package_id` bigint NOT NULL COMMENT '套餐编号',
  `package_name` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '套餐名称',
  `total_quota` int NOT NULL DEFAULT -1 COMMENT '总次数；-1 表示不限次数',
  `used_quota` int NOT NULL DEFAULT 0 COMMENT '已用次数',
  `expire_time` datetime NULL DEFAULT NULL COMMENT '会员到期时间',
  `pay_order_id` bigint NULL DEFAULT NULL COMMENT '最近一次开通的支付单编号',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_vip_member_device_fingerprint` (`device_fingerprint`)
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '会员权益表';

-- ---------------------------------------------------------------
-- 2. 初始套餐（可在管理后台「支付管理 -> 会员套餐」随时调整价格/次数/有效期）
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
-- 3. 菜单与按钮权限（父菜单按名称动态取「支付管理」，位置紧跟「应用信息」下方，兼容不同库 id 偏移）
-- ---------------------------------------------------------------

SET @vip_pay_parent_id := (SELECT `id` FROM `system_menu` WHERE `name` = '支付管理' AND `deleted` = b'0' ORDER BY `id` LIMIT 1);
SET @vip_app_sort := (SELECT `sort` FROM `system_menu` WHERE `name` = '应用信息' AND `parent_id` = @vip_pay_parent_id AND `deleted` = b'0' ORDER BY `id` LIMIT 1);

-- 仅在「会员套餐」尚未插入时，把「应用信息」之后的兄弟菜单 sort +1 腾位（幂等）
UPDATE `system_menu`
SET `sort` = `sort` + 1
WHERE `deleted` = b'0'
  AND `parent_id` = @vip_pay_parent_id
  AND `sort` > @vip_app_sort
  AND NOT EXISTS (SELECT 1 FROM (SELECT 1 FROM `system_menu` WHERE `permission` = 'pay:vip-package:query' AND `deleted` = b'0') `t`);

INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT '会员套餐', 'pay:vip-package:query', 2, @vip_app_sort + 1, @vip_pay_parent_id,
       'vip-package', 'ep:coin', 'pay/vipPackage/index', 'VipPackage', 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE @vip_pay_parent_id IS NOT NULL
  AND @vip_app_sort IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `permission` = 'pay:vip-package:query' AND `deleted` = b'0');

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

-- ---------------------------------------------------------------
-- 4. 支付应用配置提示（请在管理后台「支付管理 -> 应用信息」操作，不要用 demo）
--    新建/共用应用标识：PaySoftware（与后端 PayProperties.vipPayAppKey 默认值一致）
--      支付结果的回调地址：https://<你的域名>/admin-api/pay/vip/pay-notify
--      退款结果的回调地址：https://<你的域名>/admin-api/pay/vip/pay-notify
--    并给该应用配置「微信配置 -> 原生(Native)」的商户号与证书/密钥。
--    生产环境 yudao.pay.order-notify-url 需指向公网可访问的
--    https://<你的域名>/admin-api/pay/notify/order
-- ---------------------------------------------------------------
