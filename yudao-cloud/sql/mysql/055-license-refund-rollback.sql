-- ============================================================================
-- 055 授权订单退款权益回滚（2026-12-16）
--
-- 背景：后台「代客发起售后」已扩到所有商品订单与授权订单；仅全额退款时
-- 回滚该订单项对应的个人订阅行 / 企业授权批次。
--
-- 变更：`maxlabel_org_license` 增加 `folded_by_license_id`
--   记录旧批次是被哪个新批次折算的 —— 退掉新批次时据此精确恢复旧批次
--   （复购/续费折算场景，避免退款后把之前已付的剩余时长一起清掉）。
--
-- 口径：
--   · 个人订阅：只允许退最近一期；refunded=1 的行不再参与权益解析/续费起点
--   · 企业授权：只允许退最近一批；退款后恢复被它折算的旧批次，
--     有效容量下降时按「最近分配优先」自动撤销超额席位
--   · 部分退款不回滚权益
--
-- 上线顺序：先执行本脚本 → 再发后端；管理端无需改动。
-- 回滚：ALTER TABLE `maxlabel_org_license` DROP COLUMN `folded_by_license_id`;
--
-- 自检：
--   SELECT COUNT(*) FROM information_schema.COLUMNS
--    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'maxlabel_org_license'
--      AND COLUMN_NAME = 'folded_by_license_id';
--   期望 1。
-- ============================================================================

ALTER TABLE `maxlabel_org_license`
  ADD COLUMN `folded_by_license_id` bigint NULL DEFAULT NULL
    COMMENT '折算本批次的授权批次编号（maxlabel_org_license.id）；退款回滚时据此恢复旧批次'
    AFTER `folded_time`;
