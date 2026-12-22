# 自用SQL******** 本文件全部为自用新增 SQL，非官方脚本
-- ================================================================
-- 路线 A：新库结构 + 旧库数据（跨库搬运 + 字段转换）
-- 源库（旧微服务数据）：ruoyi-ai
-- 目标库（已恢复正确结构）：ruoyi-vue-pro
-- 两库在同一个 MySQL 服务器；后端仍连接 ruoyi-vue-pro，无需改配置。
-- ================================================================
--
-- 【执行前】
--  1. 先备份 ruoyi-vue-pro；本脚本会 TRUNCATE 48 张业务表。
--  2. 确认 ruoyi-vue-pro 已是正确结构（你已恢复，无需重建）。
--  3. 执行账号必须同时拥有 ruoyi-ai 的读取权限和 ruoyi-vue-pro 的写入权限。
--
-- 【操作步骤】
--  1. 在 phpMyAdmin 中选中 ruoyi-vue-pro 库。
--  2. 导入/执行本脚本。
--  3. 重启后端；application-local.yaml 仍指向 ruoyi-vue-pro，无需改动。
--
-- 说明：共 48 张表。44 张结构一致，直接 SELECT *；4 张有字段差异，单独映射。
-- ================================================================

SET FOREIGN_KEY_CHECKS = 0;

-- ================================================================
-- 1. 清空目标库 48 张表
-- ================================================================

-- 44 张结构一致的表
TRUNCATE TABLE `ruoyi-vue-pro`.`infra_api_access_log`;
TRUNCATE TABLE `ruoyi-vue-pro`.`infra_api_error_log`;
TRUNCATE TABLE `ruoyi-vue-pro`.`infra_codegen_column`;
TRUNCATE TABLE `ruoyi-vue-pro`.`infra_codegen_table`;
TRUNCATE TABLE `ruoyi-vue-pro`.`infra_config`;
TRUNCATE TABLE `ruoyi-vue-pro`.`infra_data_source_config`;
TRUNCATE TABLE `ruoyi-vue-pro`.`infra_file`;
TRUNCATE TABLE `ruoyi-vue-pro`.`infra_file_config`;
TRUNCATE TABLE `ruoyi-vue-pro`.`infra_file_content`;
TRUNCATE TABLE `ruoyi-vue-pro`.`infra_job`;
TRUNCATE TABLE `ruoyi-vue-pro`.`infra_job_log`;
TRUNCATE TABLE `ruoyi-vue-pro`.`system_dept`;
TRUNCATE TABLE `ruoyi-vue-pro`.`system_dict_data`;
TRUNCATE TABLE `ruoyi-vue-pro`.`system_dict_type`;
TRUNCATE TABLE `ruoyi-vue-pro`.`system_login_log`;
TRUNCATE TABLE `ruoyi-vue-pro`.`system_mail_template`;
TRUNCATE TABLE `ruoyi-vue-pro`.`system_menu`;
TRUNCATE TABLE `ruoyi-vue-pro`.`system_notice`;
TRUNCATE TABLE `ruoyi-vue-pro`.`system_notify_message`;
TRUNCATE TABLE `ruoyi-vue-pro`.`system_notify_template`;
TRUNCATE TABLE `ruoyi-vue-pro`.`system_oauth2_access_token`;
TRUNCATE TABLE `ruoyi-vue-pro`.`system_oauth2_approve`;
TRUNCATE TABLE `ruoyi-vue-pro`.`system_oauth2_client`;
TRUNCATE TABLE `ruoyi-vue-pro`.`system_oauth2_code`;
TRUNCATE TABLE `ruoyi-vue-pro`.`system_oauth2_refresh_token`;
TRUNCATE TABLE `ruoyi-vue-pro`.`system_operate_log`;
TRUNCATE TABLE `ruoyi-vue-pro`.`system_post`;
TRUNCATE TABLE `ruoyi-vue-pro`.`system_role`;
TRUNCATE TABLE `ruoyi-vue-pro`.`system_role_menu`;
TRUNCATE TABLE `ruoyi-vue-pro`.`system_sms_channel`;
TRUNCATE TABLE `ruoyi-vue-pro`.`system_sms_code`;
TRUNCATE TABLE `ruoyi-vue-pro`.`system_sms_log`;
TRUNCATE TABLE `ruoyi-vue-pro`.`system_sms_template`;
TRUNCATE TABLE `ruoyi-vue-pro`.`system_social_user`;
TRUNCATE TABLE `ruoyi-vue-pro`.`system_social_user_bind`;
TRUNCATE TABLE `ruoyi-vue-pro`.`system_tenant_package`;
TRUNCATE TABLE `ruoyi-vue-pro`.`system_user_post`;
TRUNCATE TABLE `ruoyi-vue-pro`.`system_user_role`;
TRUNCATE TABLE `ruoyi-vue-pro`.`system_users`;
TRUNCATE TABLE `ruoyi-vue-pro`.`yudao_demo01_contact`;
TRUNCATE TABLE `ruoyi-vue-pro`.`yudao_demo02_category`;
TRUNCATE TABLE `ruoyi-vue-pro`.`yudao_demo03_course`;
TRUNCATE TABLE `ruoyi-vue-pro`.`yudao_demo03_grade`;
TRUNCATE TABLE `ruoyi-vue-pro`.`yudao_demo03_student`;

-- 4 张结构差异的表
TRUNCATE TABLE `ruoyi-vue-pro`.`system_tenant`;
TRUNCATE TABLE `ruoyi-vue-pro`.`system_mail_account`;
TRUNCATE TABLE `ruoyi-vue-pro`.`system_mail_log`;
TRUNCATE TABLE `ruoyi-vue-pro`.`system_social_client`;

-- ================================================================
-- 2. 搬运 44 张结构一致的表
-- ================================================================

INSERT INTO `ruoyi-vue-pro`.`infra_api_access_log` SELECT * FROM `ruoyi-ai`.`infra_api_access_log`;
INSERT INTO `ruoyi-vue-pro`.`infra_api_error_log` SELECT * FROM `ruoyi-ai`.`infra_api_error_log`;
INSERT INTO `ruoyi-vue-pro`.`infra_codegen_column` SELECT * FROM `ruoyi-ai`.`infra_codegen_column`;
INSERT INTO `ruoyi-vue-pro`.`infra_codegen_table` SELECT * FROM `ruoyi-ai`.`infra_codegen_table`;
INSERT INTO `ruoyi-vue-pro`.`infra_config` SELECT * FROM `ruoyi-ai`.`infra_config`;
INSERT INTO `ruoyi-vue-pro`.`infra_data_source_config` SELECT * FROM `ruoyi-ai`.`infra_data_source_config`;
INSERT INTO `ruoyi-vue-pro`.`infra_file` SELECT * FROM `ruoyi-ai`.`infra_file`;
INSERT INTO `ruoyi-vue-pro`.`infra_file_config` SELECT * FROM `ruoyi-ai`.`infra_file_config`;
INSERT INTO `ruoyi-vue-pro`.`infra_file_content` SELECT * FROM `ruoyi-ai`.`infra_file_content`;
INSERT INTO `ruoyi-vue-pro`.`infra_job` SELECT * FROM `ruoyi-ai`.`infra_job`;
INSERT INTO `ruoyi-vue-pro`.`infra_job_log` SELECT * FROM `ruoyi-ai`.`infra_job_log`;
INSERT INTO `ruoyi-vue-pro`.`system_dept` SELECT * FROM `ruoyi-ai`.`system_dept`;
INSERT INTO `ruoyi-vue-pro`.`system_dict_data` SELECT * FROM `ruoyi-ai`.`system_dict_data`;
INSERT INTO `ruoyi-vue-pro`.`system_dict_type` SELECT * FROM `ruoyi-ai`.`system_dict_type`;
INSERT INTO `ruoyi-vue-pro`.`system_login_log` SELECT * FROM `ruoyi-ai`.`system_login_log`;
INSERT INTO `ruoyi-vue-pro`.`system_mail_template` SELECT * FROM `ruoyi-ai`.`system_mail_template`;
INSERT INTO `ruoyi-vue-pro`.`system_menu` SELECT * FROM `ruoyi-ai`.`system_menu`;
INSERT INTO `ruoyi-vue-pro`.`system_notice` SELECT * FROM `ruoyi-ai`.`system_notice`;
INSERT INTO `ruoyi-vue-pro`.`system_notify_message` SELECT * FROM `ruoyi-ai`.`system_notify_message`;
INSERT INTO `ruoyi-vue-pro`.`system_notify_template` SELECT * FROM `ruoyi-ai`.`system_notify_template`;
INSERT INTO `ruoyi-vue-pro`.`system_oauth2_access_token` SELECT * FROM `ruoyi-ai`.`system_oauth2_access_token`;
INSERT INTO `ruoyi-vue-pro`.`system_oauth2_approve` SELECT * FROM `ruoyi-ai`.`system_oauth2_approve`;
INSERT INTO `ruoyi-vue-pro`.`system_oauth2_client` SELECT * FROM `ruoyi-ai`.`system_oauth2_client`;
INSERT INTO `ruoyi-vue-pro`.`system_oauth2_code` SELECT * FROM `ruoyi-ai`.`system_oauth2_code`;
INSERT INTO `ruoyi-vue-pro`.`system_oauth2_refresh_token` SELECT * FROM `ruoyi-ai`.`system_oauth2_refresh_token`;
INSERT INTO `ruoyi-vue-pro`.`system_operate_log` SELECT * FROM `ruoyi-ai`.`system_operate_log`;
INSERT INTO `ruoyi-vue-pro`.`system_post` SELECT * FROM `ruoyi-ai`.`system_post`;
INSERT INTO `ruoyi-vue-pro`.`system_role` SELECT * FROM `ruoyi-ai`.`system_role`;
INSERT INTO `ruoyi-vue-pro`.`system_role_menu` SELECT * FROM `ruoyi-ai`.`system_role_menu`;
INSERT INTO `ruoyi-vue-pro`.`system_sms_channel` SELECT * FROM `ruoyi-ai`.`system_sms_channel`;
INSERT INTO `ruoyi-vue-pro`.`system_sms_code` SELECT * FROM `ruoyi-ai`.`system_sms_code`;
INSERT INTO `ruoyi-vue-pro`.`system_sms_log` SELECT * FROM `ruoyi-ai`.`system_sms_log`;
INSERT INTO `ruoyi-vue-pro`.`system_sms_template` SELECT * FROM `ruoyi-ai`.`system_sms_template`;
INSERT INTO `ruoyi-vue-pro`.`system_social_user` SELECT * FROM `ruoyi-ai`.`system_social_user`;
INSERT INTO `ruoyi-vue-pro`.`system_social_user_bind` SELECT * FROM `ruoyi-ai`.`system_social_user_bind`;
INSERT INTO `ruoyi-vue-pro`.`system_tenant_package` SELECT * FROM `ruoyi-ai`.`system_tenant_package`;
INSERT INTO `ruoyi-vue-pro`.`system_user_post` SELECT * FROM `ruoyi-ai`.`system_user_post`;
INSERT INTO `ruoyi-vue-pro`.`system_user_role` SELECT * FROM `ruoyi-ai`.`system_user_role`;
INSERT INTO `ruoyi-vue-pro`.`system_users` SELECT * FROM `ruoyi-ai`.`system_users`;
INSERT INTO `ruoyi-vue-pro`.`yudao_demo01_contact` SELECT * FROM `ruoyi-ai`.`yudao_demo01_contact`;
INSERT INTO `ruoyi-vue-pro`.`yudao_demo02_category` SELECT * FROM `ruoyi-ai`.`yudao_demo02_category`;
INSERT INTO `ruoyi-vue-pro`.`yudao_demo03_course` SELECT * FROM `ruoyi-ai`.`yudao_demo03_course`;
INSERT INTO `ruoyi-vue-pro`.`yudao_demo03_grade` SELECT * FROM `ruoyi-ai`.`yudao_demo03_grade`;
INSERT INTO `ruoyi-vue-pro`.`yudao_demo03_student` SELECT * FROM `ruoyi-ai`.`yudao_demo03_student`;

-- ================================================================
-- 3. 搬运 4 张结构差异的表（字段映射）
-- ================================================================

-- 1) system_tenant：旧 website（单域名） -> 新 websites（多域名）
INSERT INTO `ruoyi-vue-pro`.`system_tenant`
  (`id`, `name`, `contact_user_id`, `contact_name`, `contact_mobile`, `status`, `websites`, `package_id`, `expire_time`, `account_count`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT
  `id`, `name`, `contact_user_id`, `contact_name`, `contact_mobile`, `status`, `website`, `package_id`, `expire_time`, `account_count`, `creator`, `create_time`, `updater`, `update_time`, `deleted`
FROM `ruoyi-ai`.`system_tenant`;

-- 2) system_mail_account：新库多 timeout 字段，填 NULL
INSERT INTO `ruoyi-vue-pro`.`system_mail_account`
  (`id`, `mail`, `username`, `password`, `host`, `port`, `ssl_enable`, `starttls_enable`, `timeout`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT
  `id`, `mail`, `username`, `password`, `host`, `port`, `ssl_enable`, `starttls_enable`, NULL, `creator`, `create_time`, `updater`, `update_time`, `deleted`
FROM `ruoyi-ai`.`system_mail_account`;

-- 3) system_mail_log：旧 to_mail -> 新 to_mails；新库新增 cc_mails / bcc_mails
INSERT INTO `ruoyi-vue-pro`.`system_mail_log`
  (`id`, `user_id`, `user_type`, `to_mails`, `cc_mails`, `bcc_mails`, `account_id`, `from_mail`, `template_id`, `template_code`, `template_nickname`, `template_title`, `template_content`, `template_params`, `send_status`, `send_time`, `send_message_id`, `send_exception`, `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT
  `id`, `user_id`, `user_type`, `to_mail`, NULL, NULL, `account_id`, `from_mail`, `template_id`, `template_code`, `template_nickname`, `template_title`, `template_content`, `template_params`, `send_status`, `send_time`, `send_message_id`, `send_exception`, `creator`, `create_time`, `updater`, `update_time`, `deleted`
FROM `ruoyi-ai`.`system_mail_log`;

-- 4) system_social_client：新库多 public_key 字段，填 NULL
INSERT INTO `ruoyi-vue-pro`.`system_social_client`
  (`id`, `name`, `social_type`, `user_type`, `client_id`, `client_secret`, `agent_id`, `public_key`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`)
SELECT
  `id`, `name`, `social_type`, `user_type`, `client_id`, `client_secret`, `agent_id`, NULL, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`
FROM `ruoyi-ai`.`system_social_client`;

SET FOREIGN_KEY_CHECKS = 1;

-- ================================================================
-- 4. 执行后验证
-- ================================================================

-- SELECT id, name, websites FROM `ruoyi-vue-pro`.`system_tenant` WHERE name = 'gtnes';
-- SELECT COUNT(*) FROM `ruoyi-vue-pro`.`system_users`;
-- SELECT COUNT(*) FROM `ruoyi-vue-pro`.`system_menu`;
-- SELECT COUNT(*) FROM `ruoyi-vue-pro`.`system_role_menu`;
