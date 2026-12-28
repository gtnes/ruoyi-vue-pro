# 自用SQL******** 本文件全部为自用新增 SQL，非官方脚本
-- ================================================================
-- 软件使用记录支持多软件共存：唯一键从「设备指纹」改为「设备指纹 + 软件类别」
-- 背景：同一设备可能运行多个软件（9GridTools=1、Documentlayout=2），
--       各软件应各自保留一条使用记录，互不覆盖。
-- 可重复执行（幂等）。执行后需重新部署最新后端再启动服务。
-- ================================================================

-- 1. 删除旧唯一索引 uk_device_fingerprint（存在才删）
SET @idx_exists = (SELECT COUNT(*) FROM information_schema.statistics
                   WHERE table_schema = DATABASE()
                   AND table_name = 'infra_gtnes_software_record'
                   AND index_name = 'uk_device_fingerprint');
SET @sql = IF(@idx_exists > 0,
              'ALTER TABLE `infra_gtnes_software_record` DROP INDEX `uk_device_fingerprint`',
              'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 2. 新增联合唯一索引 uk_fingerprint_apptype（不存在才加）
SET @idx_exists = (SELECT COUNT(*) FROM information_schema.statistics
                   WHERE table_schema = DATABASE()
                   AND table_name = 'infra_gtnes_software_record'
                   AND index_name = 'uk_fingerprint_apptype');
SET @sql = IF(@idx_exists = 0,
              'ALTER TABLE `infra_gtnes_software_record` ADD UNIQUE INDEX `uk_fingerprint_apptype` (`device_fingerprint`, `app_type`)',
              'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 3. 字典：软件类别新增 Documentlayout = 2（幂等）
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 2, 'Documentlayout', '2', 'software_type', 0, '', '', '', '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_dict_data` WHERE `dict_type` = 'software_type' AND `value` = '2' AND `deleted` = b'0');

-- 4. 字典：软件名称新增 Documentlayout（幂等）
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT 2, 'Documentlayout', 'Documentlayout', 'software_name', 0, '', '', '', '1', NOW(), '1', NOW(), b'0'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM `system_dict_data` WHERE `dict_type` = 'software_name' AND `value` = 'Documentlayout' AND `deleted` = b'0');
