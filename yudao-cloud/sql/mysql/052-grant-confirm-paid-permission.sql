-- ============================================================================
-- 052 补齐「确认对公转账收款」权限（2026-12-14）
--
-- 现象
-- ----------------------------------------------------------------------------
--   租户 162 的后台账号在订单详情「订单状态」处、订单列表操作列**看不到**
--   「确认收款」按钮，但接口本身是通的。
--
-- 原因
-- ----------------------------------------------------------------------------
--   008 对公转账的按钮受独立权限点 `trade:order:confirm-paid` 控制（资金动作，
--   刻意与 `trade:order:update` 分开）。013-corporate-transfer-menus.sql 只把
--   它**登记成菜单**（system_menu.id = 12742），没有给既有角色授权。
--   租户 162 的「租户管理员」（role 164，2026-09-27 创建）早于这个菜单，
--   所以 system_role_menu 里没有对应行：
--     · 前端 `v-hasPermi` 只认权限串 → 按钮被整块从 DOM 删掉
--     · 后端 `@PreAuthorize` → 直接点接口也会 403
--   租户 163 的测试管理员（role 165）是 2026-11-04 新建的，建角色时全量继承
--   了菜单，所以那边一直看得到 —— 这也是"测试环境有、正式环境没有"的原因。
--
-- 口径
-- ----------------------------------------------------------------------------
--   只授给**已经有「订单更新」（trade:order:update）的角色**：
--   当前就是两个租户管理员（164 / 165），等价于「能管订单的人能确认到账」，
--   不扩大到其他角色。财务角色（role 166）目前一条菜单都没有，需要先在
--   角色管理里配好订单查询，再单独勾这个权限点，本脚本不替它补。
--
-- 幂等
-- ----------------------------------------------------------------------------
--   重复执行不会插出第二行（LEFT JOIN 已存在的 ACL 行过滤）。
--
-- 生效方式
-- ----------------------------------------------------------------------------
--   执行后管理员必须**退出重新登录** —— 菜单/权限随登录接口下发并缓存。
--
-- 上线顺序
-- ----------------------------------------------------------------------------
--   无代码改动，直接在生产库执行本脚本即可（后端 / 管理端无需发版）。
--
-- 回滚
-- ----------------------------------------------------------------------------
--   DELETE FROM `system_role_menu`
--    WHERE `menu_id` = (SELECT `id` FROM `system_menu`
--                        WHERE `permission` = 'trade:order:confirm-paid' AND `deleted` = b'0');
--   （只删授权行，不动菜单本身）
--
-- 执行记录
-- ----------------------------------------------------------------------------
--   2026-12-14 已在生产库执行：插入 1 行（role_id=164，tenant_id=162，
--   menu_id=12742）；回查权限行现有 164 / 165 两条。
--   Redis 侧 menu_role_ids:12742、permission_menu_ids:trade:order:confirm-paid
--   两个缓存键执行时均不存在，无需失效；管理员重新登录即可看到按钮。
-- ============================================================================

SET @update_menu_id = (
  SELECT `id` FROM `system_menu`
   WHERE `permission` = 'trade:order:update' AND `deleted` = b'0'
   ORDER BY `id` LIMIT 1
);

SET @confirm_menu_id = (
  SELECT `id` FROM `system_menu`
   WHERE `permission` = 'trade:order:confirm-paid' AND `deleted` = b'0'
   ORDER BY `id` LIMIT 1
);

INSERT INTO `system_role_menu`
  (`role_id`, `menu_id`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`)
SELECT t.`role_id`, @confirm_menu_id, 'deploy', NOW(), 'deploy', NOW(), b'0', t.`tenant_id`
  FROM (
    SELECT rm.`role_id`, rm.`tenant_id`
      FROM `system_role_menu` rm
      JOIN `system_role` r
        ON r.`id` = rm.`role_id`
       AND r.`deleted` = b'0'
       AND r.`status` = 0
      LEFT JOIN `system_role_menu` existed
        ON existed.`menu_id` = @confirm_menu_id
       AND existed.`role_id` = rm.`role_id`
       AND existed.`deleted` = b'0'
     WHERE rm.`menu_id` = @update_menu_id
       AND rm.`deleted` = b'0'
       AND existed.`id` IS NULL
  ) t
 WHERE @confirm_menu_id IS NOT NULL;

-- ---------------------------------------------------------------------------
-- 自检（执行后跑一遍）：
--
--   SELECT rm.role_id, r.name, r.tenant_id
--     FROM system_role_menu rm
--     JOIN system_role r ON r.id = rm.role_id
--    WHERE rm.menu_id = (SELECT id FROM system_menu
--                         WHERE permission = 'trade:order:confirm-paid' AND deleted = b'0')
--      AND rm.deleted = b'0' AND r.deleted = b'0';
--   期望：租户 162 的 164、租户 163 的 165 都在结果里。
--
-- 验收：用 ywcfadmin **重新登录** 管理端 → 订单中心 → 商品订单 / 授权订单
--       → 打开 o202612141511441（待收款）→ 详情「订单状态」处应出现「确认收款」。
-- ---------------------------------------------------------------------------
