# 自用SQL********
-- 菜单组件路径升级：对齐 yudao-ui-admin-vue3 2026.11 与官方后端 2026.11 的菜单定义
-- 依据：ruoyi-vue-pro upstream/master-jdk17:sql/mysql/ruoyi-vue-pro.sql
-- 背景：前端升级后视图目录改为 kebab-case，AI/IoT 模块重组；后端 system_menu.component 仍是旧值，
--       导致 src/utils/router-helper.ts 输出「未找到菜单...的视图组件」诊断。
-- 执行前请备份 system_menu 表。

-- 1) 仍存在的菜单：把旧组件路径更新为官方新路径
UPDATE `system_menu` SET `component` = 'system/tenant/package/index' WHERE `component` = 'system/tenantPackage/index' AND `deleted` = 0;
UPDATE `system_menu` SET `component` = 'system/operate-log/index' WHERE `component` = 'system/operatelog/index' AND `deleted` = 0;
UPDATE `system_menu` SET `component` = 'system/login-log/index' WHERE `component` = 'system/loginlog/index' AND `deleted` = 0;
UPDATE `system_menu` SET `component` = 'infra/data-source-config/index' WHERE `component` = 'infra/dataSourceConfig/index' AND `deleted` = 0;
UPDATE `system_menu` SET `component` = 'infra/api-access-log/index' WHERE `component` = 'infra/apiAccessLog/index' AND `deleted` = 0;
UPDATE `system_menu` SET `component` = 'infra/api-error-log/index' WHERE `component` = 'infra/apiErrorLog/index' AND `deleted` = 0;
UPDATE `system_menu` SET `component` = 'infra/web-socket/index' WHERE `component` = 'infra/webSocket/index' AND `deleted` = 0;
UPDATE `system_menu` SET `component` = 'infra/file-config/index' WHERE `component` = 'infra/fileConfig/index' AND `deleted` = 0;
UPDATE `system_menu` SET `component` = 'pay/wallet/recharge-package/index' WHERE `component` = 'pay/wallet/rechargePackage/index' AND `deleted` = 0;
UPDATE `system_menu` SET `component` = 'report/go-view/index' WHERE `component` = 'report/goview/index' AND `deleted` = 0;
UPDATE `system_menu` SET `component` = 'bpm/process-listener/index' WHERE `component` = 'bpm/processListener/index' AND `deleted` = 0;
UPDATE `system_menu` SET `component` = 'bpm/process-expression/index' WHERE `component` = 'bpm/processExpression/index' AND `deleted` = 0;
UPDATE `system_menu` SET `component` = 'bpm/process-instance/manager/index' WHERE `component` = 'bpm/processInstance/manager/index' AND `deleted` = 0;
UPDATE `system_menu` SET `component` = 'bpm/process-instance/create/index' WHERE `component` = 'bpm/processInstance/create/index' AND `deleted` = 0;
UPDATE `system_menu` SET `component` = 'bpm/process-instance/index' WHERE `component` = 'bpm/processInstance/index' AND `deleted` = 0;
UPDATE `system_menu` SET `component` = 'mall/trade/after-sale/index' WHERE `component` = 'mall/trade/afterSale/index' AND `deleted` = 0;
UPDATE `system_menu` SET `component` = 'mall/trade/delivery/express-template/index' WHERE `component` = 'mall/trade/delivery/expressTemplate/index' AND `deleted` = 0;
UPDATE `system_menu` SET `component` = 'mall/trade/delivery/pick-up-store/index' WHERE `component` = 'mall/trade/delivery/pickUpStore/index' AND `deleted` = 0;
UPDATE `system_menu` SET `component` = 'mall/trade/delivery/pick-up-order/index' WHERE `component` = 'mall/trade/delivery/pickUpOrder/index' AND `deleted` = 0;
UPDATE `system_menu` SET `component` = 'mall/promotion/discount-activity/index' WHERE `component` = 'mall/promotion/discountActivity/index' AND `deleted` = 0;
UPDATE `system_menu` SET `component` = 'mall/promotion/reward-activity/index' WHERE `component` = 'mall/promotion/rewardActivity/index' AND `deleted` = 0;
UPDATE `system_menu` SET `component` = 'mp/auto-reply/index' WHERE `component` = 'mp/autoReply/index' AND `deleted` = 0;
UPDATE `system_menu` SET `component` = 'mp/free-publish/index' WHERE `component` = 'mp/freePublish/index' AND `deleted` = 0;
UPDATE `system_menu` SET `component` = 'crm/customer/pool-config/index' WHERE `component` = 'crm/customer/poolConfig/index' AND `deleted` = 0;
UPDATE `system_menu` SET `component` = 'crm/customer/limit-config/index' WHERE `component` = 'crm/customer/limitConfig/index' AND `deleted` = 0;

-- AI 模块重组：旧页面迁移到官方新页面
UPDATE `system_menu` SET `component` = 'ai/session/my/index' WHERE `component` = 'ai/chat/index/index.vue' AND `deleted` = 0;
UPDATE `system_menu` SET `component` = 'ai/creation/image/my/index' WHERE `component` = 'ai/image/index/index.vue' AND `deleted` = 0;
UPDATE `system_menu` SET `component` = 'ai/creation/write/my/index' WHERE `component` = 'ai/write/index/index.vue' AND `deleted` = 0;
UPDATE `system_menu` SET `component` = 'ai/creation/music/my/index' WHERE `component` = 'ai/music/index/index.vue' AND `deleted` = 0;
UPDATE `system_menu` SET `component` = 'ai/knowledge/my/index' WHERE `component` = 'ai/knowledge/knowledge/index' AND `deleted` = 0;
UPDATE `system_menu` SET `component` = 'ai/workflow/my/index' WHERE `component` = 'ai/workflow/index.vue' AND `deleted` = 0;
UPDATE `system_menu` SET `component` = 'ai/creation/mindmap/my/index' WHERE `component` = 'ai/mindmap/index/index.vue' AND `deleted` = 0;
UPDATE `system_menu` SET `component` = 'ai/model/index' WHERE `component` = 'ai/model/model/index.vue' AND `deleted` = 0;
UPDATE `system_menu` SET `component` = 'ai/tool/manager/index' WHERE `component` = 'ai/model/tool/index.vue' AND `deleted` = 0;
UPDATE `system_menu` SET `component` = 'ai/session/manager/index' WHERE `component` = 'ai/chat/manager/index.vue' AND `deleted` = 0;
UPDATE `system_menu` SET `component` = 'ai/creation/image/manager/index' WHERE `component` = 'ai/image/manager/index.vue' AND `deleted` = 0;
UPDATE `system_menu` SET `component` = 'ai/creation/music/manager/index' WHERE `component` = 'ai/music/manager/index.vue' AND `deleted` = 0;
UPDATE `system_menu` SET `component` = 'ai/creation/write/manager/index' WHERE `component` = 'ai/write/manager/index.vue' AND `deleted` = 0;
UPDATE `system_menu` SET `component` = 'ai/creation/mindmap/manager/index' WHERE `component` = 'ai/mindmap/manager/index' AND `deleted` = 0;

-- IoT 模块重命名
UPDATE `system_menu` SET `component` = 'iot/thing-model/index' WHERE `component` = 'iot/thingmodel/index' AND `deleted` = 0;
UPDATE `system_menu` SET `component` = 'iot/rule/data/index' WHERE `component` = 'iot/rule/databridge/index' AND `deleted` = 0;

-- 2) 官方 2026.11 已移除的菜单：删除菜单及其子权限，避免残留无效路由
DELETE c FROM `system_menu` c
JOIN `system_menu` p ON c.`parent_id` = p.`id`
WHERE p.`component` IN ('ai/model/apiKey/index.vue', 'ai/model/chatRole/index.vue', 'iot/plugin/index')
  AND p.`deleted` = 0;

DELETE FROM `system_menu`
WHERE `component` IN ('ai/model/apiKey/index.vue', 'ai/model/chatRole/index.vue', 'iot/plugin/index')
  AND `deleted` = 0;

-- 3) 移除上面的「插件管理」后，其父目录（path=operations，component 为空）会变成空目录，
--    官方路由会对空目录报「未找到菜单...的视图组件」。仅当该目录已无有效子菜单时删除它。
DELETE m FROM `system_menu` m
LEFT JOIN (SELECT DISTINCT `parent_id` FROM `system_menu` WHERE `deleted` = 0) c ON c.`parent_id` = m.`id`
WHERE m.`path` = 'operations'
  AND (m.`component` = '' OR m.`component` IS NULL)
  AND m.`deleted` = 0
  AND c.`parent_id` IS NULL;
