-- ============================================================
-- 051 代客订单「微信支付链接」
--
-- 背景：017 代客下单只支持后台展示微信/支付宝二维码（客户当面扫码）。
-- 本脚本给代客订单加一个**一次性支付令牌**，后台在代客下单页生成
-- 「微信内支付」链接发给客户；客户打开链接后经公众号 OAuth 取 openid，
-- 走 wx_pub（JSAPI）完成支付。拿到链接的任何人可支付（所有者 2026-12-03 拍板）。
--
-- 口径：
--   · 令牌只在「代客下单页」创建订单时生成；后台订单详情**不**提供生成入口
--     （沿用 017 Q130「离开代客下单页后不提供继续收款」）
--   · 链接失效只看订单状态与支付超时，不额外维护过期时间
--   · 令牌全局唯一；NULL 表示该订单没有支付链接
--
-- 上线顺序：先执行本脚本 → 再发后端 → 最后发管理端 / 门面站
-- 回滚：DROP INDEX + DROP COLUMN（已发出的链接立即失效）
-- ============================================================

ALTER TABLE `trade_order`
    ADD COLUMN `agent_pay_token` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL
        COMMENT '代客订单微信支付链接令牌（NULL = 无支付链接）' AFTER `agent_user_id`,
    ADD UNIQUE INDEX `uk_agent_pay_token` (`agent_pay_token` ASC) USING BTREE;
