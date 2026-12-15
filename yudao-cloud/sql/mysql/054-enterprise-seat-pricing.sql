-- ============================================================================
-- 054 企业版席位价格阶梯优惠配置（2026-12-15）
--
-- 内容：把企业版授权 SKU 的原价配置为 ¥160/席/年（16000 分）。
--   定价公式（025 / Q177，由后端计算）：
--     N < 5        : 160 × N
--     5 <= N < 10  : 680 + (N - 5) × 160
--     N >= 10      : 1280 + (N - 10) × 160
--   5 席 ¥680、10 席 ¥1280 为优惠价；周期固定 12 个月。
--
-- 上线顺序：先执行本脚本 → 再发后端 → 最后发门面站；管理端不变，无表结构变更。
--
-- 回滚：把两张表的价格改回 138000（原价 ¥1380/席/年）。
--
-- 自检：
--   SELECT id, spu_id, price, market_price FROM product_sku WHERE spu_id = 931 AND deleted = b'0';
--   SELECT id, name, price, market_price FROM product_spu WHERE id = 931 AND deleted = b'0';
--   期望 price = 16000。
-- ============================================================================

UPDATE `product_sku`
   SET `price` = 16000, `market_price` = 16000, `update_time` = NOW()
 WHERE `spu_id` = 931
   AND `deleted` = b'0';

UPDATE `product_spu`
   SET `price` = 16000, `market_price` = 16000, `update_time` = NOW()
 WHERE `id` = 931
   AND `deleted` = b'0';
