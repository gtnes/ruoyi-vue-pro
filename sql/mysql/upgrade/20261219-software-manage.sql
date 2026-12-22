# 自用SQL******** 本文件全部为自用新增 SQL，非官方脚本
-- ================================================================
-- 软件管理（版本管理 / 软件使用记录）迁移脚本
-- 从 yudao-cloud-gtnes 微服务迁移到 ruoyi-vue-pro 单服务
-- 若单服务复用微服务原数据库（yudao-gtnes），表和菜单通常已存在，本脚本可重复执行，不会重复插入。
-- ================================================================

-- ---------------------------------------------------------------
-- 1. 表结构（CREATE TABLE IF NOT EXISTS：已存在则跳过）
-- ---------------------------------------------------------------

CREATE TABLE IF NOT EXISTS `infra_gtnes_software_manage` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '软件名称',
  `version` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '版本号',
  `platform` tinyint NOT NULL COMMENT '软件平台：1=Windows, 3=macOS, 5=Linux',
  `bit` tinyint NULL DEFAULT 0 COMMENT '位版本：0=通用, 1=32位, 2=64位',
  `description` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '简介',
  `download_url` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '下载地址',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '软件管理（版本）表';

CREATE TABLE IF NOT EXISTS `infra_gtnes_software_record` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '编号',
  `ip` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT 'IP地址',
  `ip_home_location` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT 'IP归属地',
  `app_type` int NULL DEFAULT NULL COMMENT '软件类别：1=9GridTools',
  `version` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '版本号',
  `platform` int NULL DEFAULT NULL COMMENT '软件平台：1=Windows, 3=macOS, 5=Linux',
  `bit` int NULL DEFAULT NULL COMMENT '位版本：0=通用, 1=32位, 2=64位',
  `device_fingerprint` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '设备指纹',
  `os_release` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '系统版本',
  `description` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '描述',
  `total_update_count` int NULL DEFAULT 0 COMMENT '总更新次数',
  `today_update_count` int NULL DEFAULT 0 COMMENT '今日更新次数',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_device_fingerprint` (`device_fingerprint`)
) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '软件使用记录表';

-- ---------------------------------------------------------------
-- 2. 菜单：软件管理（目录） + 版本管理、软件使用记录（菜单）
--    权限标识与后端 Controller 的 @PreAuthorize 保持一致
-- ---------------------------------------------------------------

-- 软件管理目录（parent_id = 2，即「基础设施」；如实际菜单挂在别处，可调整 parent_id）
INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT '软件管理', '', 1, 30, 2, 'software', 'ep:box', NULL, NULL, 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `name` = '软件管理' AND `deleted` = b'0');

-- 版本管理（父菜单为「软件管理」）
INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT '版本管理', 'infra:software-manage:query', 2, 1,
       (SELECT `id` FROM `system_menu` WHERE `name` = '软件管理' AND `deleted` = b'0' ORDER BY `id` DESC LIMIT 1),
       'software-manage', 'ep:document', 'infra/gtnes/softwareManage/index', 'SoftwareManage', 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `name` = '版本管理' AND `deleted` = b'0');

-- 软件使用记录（父菜单为「软件管理」）
INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT '软件使用记录', 'infra:software-record:query', 2, 2,
       (SELECT `id` FROM `system_menu` WHERE `name` = '软件管理' AND `deleted` = b'0' ORDER BY `id` DESC LIMIT 1),
       'software-record', 'ep:data-analysis', 'infra/gtnes/softwarerecord/index', 'SoftwareRecord', 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `name` = '软件使用记录' AND `deleted` = b'0');

-- ---------------------------------------------------------------
-- 3. 按钮权限（增删改导出）：挂在对应菜单下，type = 3
-- ---------------------------------------------------------------

INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT '软件管理新增', 'infra:software-manage:create', 3, 1,
       (SELECT `id` FROM `system_menu` WHERE `name` = '版本管理' AND `deleted` = b'0' ORDER BY `id` DESC LIMIT 1),
       '', '#', NULL, NULL, 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `permission` = 'infra:software-manage:create' AND `deleted` = b'0');

INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT '软件管理更新', 'infra:software-manage:update', 3, 2,
       (SELECT `id` FROM `system_menu` WHERE `name` = '版本管理' AND `deleted` = b'0' ORDER BY `id` DESC LIMIT 1),
       '', '#', NULL, NULL, 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `permission` = 'infra:software-manage:update' AND `deleted` = b'0');

INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT '软件管理删除', 'infra:software-manage:delete', 3, 3,
       (SELECT `id` FROM `system_menu` WHERE `name` = '版本管理' AND `deleted` = b'0' ORDER BY `id` DESC LIMIT 1),
       '', '#', NULL, NULL, 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `permission` = 'infra:software-manage:delete' AND `deleted` = b'0');

INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT '软件管理导出', 'infra:software-manage:export', 3, 4,
       (SELECT `id` FROM `system_menu` WHERE `name` = '版本管理' AND `deleted` = b'0' ORDER BY `id` DESC LIMIT 1),
       '', '#', NULL, NULL, 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `permission` = 'infra:software-manage:export' AND `deleted` = b'0');

INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT '软件使用记录新增', 'infra:software-record:create', 3, 1,
       (SELECT `id` FROM `system_menu` WHERE `name` = '软件使用记录' AND `deleted` = b'0' ORDER BY `id` DESC LIMIT 1),
       '', '#', NULL, NULL, 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `permission` = 'infra:software-record:create' AND `deleted` = b'0');

INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT '软件使用记录更新', 'infra:software-record:update', 3, 2,
       (SELECT `id` FROM `system_menu` WHERE `name` = '软件使用记录' AND `deleted` = b'0' ORDER BY `id` DESC LIMIT 1),
       '', '#', NULL, NULL, 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `permission` = 'infra:software-record:update' AND `deleted` = b'0');

INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT '软件使用记录删除', 'infra:software-record:delete', 3, 3,
       (SELECT `id` FROM `system_menu` WHERE `name` = '软件使用记录' AND `deleted` = b'0' ORDER BY `id` DESC LIMIT 1),
       '', '#', NULL, NULL, 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `permission` = 'infra:software-record:delete' AND `deleted` = b'0');

INSERT INTO `system_menu` (`name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT '软件使用记录导出', 'infra:software-record:export', 3, 4,
       (SELECT `id` FROM `system_menu` WHERE `name` = '软件使用记录' AND `deleted` = b'0' ORDER BY `id` DESC LIMIT 1),
       '', '#', NULL, NULL, 0, b'1', b'1', b'1', '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_menu` WHERE `permission` = 'infra:software-record:export' AND `deleted` = b'0');

-- ---------------------------------------------------------------
-- 4. 字典类型 + 字典数据（幂等）
-- ---------------------------------------------------------------

INSERT INTO `system_dict_type` (`name`, `type`, `status`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT '软件名称', 'software_name', 0, '软件管理 - 软件名称', '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_dict_type` WHERE `type` = 'software_name' AND `deleted` = b'0');

INSERT INTO `system_dict_type` (`name`, `type`, `status`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT '软件平台', 'software_platform', 0, '软件管理 - 软件平台', '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_dict_type` WHERE `type` = 'software_platform' AND `deleted` = b'0');

INSERT INTO `system_dict_type` (`name`, `type`, `status`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT '位版本', 'software_bit', 0, '软件管理 - 位版本', '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_dict_type` WHERE `type` = 'software_bit' AND `deleted` = b'0');

INSERT INTO `system_dict_type` (`name`, `type`, `status`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT '软件类别', 'software_type', 0, '软件管理 - 软件类别', '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_dict_type` WHERE `type` = 'software_type' AND `deleted` = b'0');

-- 软件名称：按实际软件补充，示例 9GridTools
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 1, '9GridTools', '9GridTools', 'software_name', 0, '', '', '', '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_dict_data` WHERE `dict_type` = 'software_name' AND `value` = '9GridTools' AND `deleted` = b'0');

-- 软件平台：1=Windows, 3=macOS, 5=Linux
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 1, 'Windows', '1', 'software_platform', 0, '', '', '', '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_dict_data` WHERE `dict_type` = 'software_platform' AND `value` = '1' AND `deleted` = b'0');

INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 2, 'macOS', '3', 'software_platform', 0, '', '', '', '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_dict_data` WHERE `dict_type` = 'software_platform' AND `value` = '3' AND `deleted` = b'0');

INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 3, 'Linux', '5', 'software_platform', 0, '', '', '', '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_dict_data` WHERE `dict_type` = 'software_platform' AND `value` = '5' AND `deleted` = b'0');

-- 位版本：0=通用, 1=32位, 2=64位
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 1, '通用', '0', 'software_bit', 0, '', '', '', '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_dict_data` WHERE `dict_type` = 'software_bit' AND `value` = '0' AND `deleted` = b'0');

INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 2, '32位', '1', 'software_bit', 0, '', '', '', '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_dict_data` WHERE `dict_type` = 'software_bit' AND `value` = '1' AND `deleted` = b'0');

INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 3, '64位', '2', 'software_bit', 0, '', '', '', '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_dict_data` WHERE `dict_type` = 'software_bit' AND `value` = '2' AND `deleted` = b'0');

-- 软件类别：1=9GridTools
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 1, '9GridTools', '1', 'software_type', 0, '', '', '', '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_dict_data` WHERE `dict_type` = 'software_type' AND `value` = '1' AND `deleted` = b'0');
