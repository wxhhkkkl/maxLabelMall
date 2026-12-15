-- ============================================================================
-- 053 个人用户企业认证（2026-12-14）
--
-- 内容：
--   1. 新表 maxlabel_org_certification（企业认证申请）
--   2. maxlabel_org 增加 credit_code（统一社会信用代码，存量可空）
--   3. 菜单「企业认证审核」（软件管理下）+ 两个权限点 + 角色授权
--
-- 上线顺序：
--   先执行本脚本 → 再发后端 → 再发管理端 → 最后发门面站；管理员需重新登录刷新菜单。
--
-- 口径（spec Q173~Q176）：
--   · 通过时新建企业主体，申请人为唯一 OWNER；不发放授权/席位
--   · 同名或同信用代码企业已存在时，通过被拒绝，由运营人工处理
--   · 信用代码不做唯一键；存量企业可为空
--
-- 回滚：
--   DELETE FROM system_role_menu WHERE menu_id IN (
--     SELECT id FROM system_menu WHERE permission LIKE 'member:org-cert:%');
--   DELETE FROM system_menu WHERE permission LIKE 'member:org-cert:%';
--   DROP TABLE IF EXISTS maxlabel_org_certification;
--   ALTER TABLE maxlabel_org DROP COLUMN credit_code;
--   ⚠️ 回滚会丢认证申请与已写入的信用代码，执行前先导出。
-- ============================================================================

-- ---------------------------------------------------------------------------
-- 1. 企业认证申请表
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `maxlabel_org_certification` (
  `id`              bigint       NOT NULL AUTO_INCREMENT COMMENT '编号',
  `member_id`       bigint       NOT NULL COMMENT '申请人，关联 member_user.id',
  `enterprise_name` varchar(128) NOT NULL COMMENT '企业名称（提交时去首尾空格）',
  `credit_code`     varchar(32)  NOT NULL COMMENT '统一社会信用代码（18 位，保存大写）',
  `contact_name`    varchar(64)  NOT NULL COMMENT '联系人姓名',
  `contact_mobile`  varchar(20)  NOT NULL COMMENT '联系人手机号（11 位）',
  `status`          tinyint      NOT NULL DEFAULT 0 COMMENT '状态：0 待审核 1 已通过 2 已驳回',
  `org_id`          bigint       NULL DEFAULT NULL COMMENT '通过后创建的企业编号，关联 maxlabel_org.id',
  `reviewer_id`     bigint       NULL DEFAULT NULL COMMENT '审核人，关联 system_users.id',
  `review_time`     datetime     NULL DEFAULT NULL COMMENT '审核时间',
  `reject_reason`   varchar(500) NULL DEFAULT NULL COMMENT '驳回原因（驳回时必填）',
  `creator`         varchar(64)  NULL DEFAULT '' COMMENT '创建者',
  `create_time`     datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '提交时间',
  `updater`         varchar(64)  NULL DEFAULT '' COMMENT '更新者',
  `update_time`     datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted`         bit(1)       NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id`       bigint       NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_member_status` (`tenant_id` ASC, `member_id` ASC, `status` ASC, `id` ASC) USING BTREE,
  INDEX `idx_status` (`tenant_id` ASC, `status` ASC, `id` ASC) USING BTREE,
  INDEX `idx_name` (`tenant_id` ASC, `enterprise_name` ASC) USING BTREE,
  INDEX `idx_credit` (`tenant_id` ASC, `credit_code` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci
  COMMENT = 'MaxLabel 企业认证申请';

-- ---------------------------------------------------------------------------
-- 2. maxlabel_org 增加 credit_code（幂等）
-- ---------------------------------------------------------------------------
SET @col_exists = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
   WHERE TABLE_SCHEMA = DATABASE()
     AND TABLE_NAME = 'maxlabel_org'
     AND COLUMN_NAME = 'credit_code'
);
SET @sql = IF(@col_exists = 0,
  'ALTER TABLE `maxlabel_org`
     ADD COLUMN `credit_code` varchar(32) NULL DEFAULT NULL
       COMMENT ''统一社会信用代码（企业认证通过时写入；存量企业可空）''
       AFTER `name`',
  'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @idx_exists = (
  SELECT COUNT(*) FROM information_schema.STATISTICS
   WHERE TABLE_SCHEMA = DATABASE()
     AND TABLE_NAME = 'maxlabel_org'
     AND INDEX_NAME = 'idx_credit_code'
);
SET @sql = IF(@idx_exists = 0,
  'ALTER TABLE `maxlabel_org`
     ADD INDEX `idx_credit_code` (`tenant_id` ASC, `credit_code` ASC) USING BTREE',
  'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------------
-- 3. 菜单 / 权限
-- ---------------------------------------------------------------------------
SET @software_menu_id = (
  SELECT `id` FROM `system_menu`
   WHERE `name` = '软件管理' AND `path` = '/software' AND `parent_id` = 0 AND `deleted` = b'0'
   ORDER BY `id` LIMIT 1
);

-- 3.1 页面：企业认证审核（紧跟「企业管理」sort 30）
INSERT INTO `system_menu`
  (`name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`,
   `component_name`, `status`, `visible`, `keep_alive`, `always_show`,
   `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT '企业认证审核', 'member:org-cert:query', 2, 35, @software_menu_id,
       'enterprise-cert', 'ep:document-checked', 'member/enterprise-cert/index',
       'MemberEnterpriseCert', 0, b'1', b'0', b'1',
       '', NOW(), '', NOW(), b'0'
  FROM DUAL
 WHERE @software_menu_id IS NOT NULL
   AND NOT EXISTS (
     SELECT 1 FROM (SELECT `id` FROM `system_menu`
                      WHERE `permission` = 'member:org-cert:query') AS existed
   );

SET @cert_page_id = (
  SELECT `id` FROM `system_menu`
   WHERE `permission` = 'member:org-cert:query' AND `deleted` = b'0'
   ORDER BY `id` LIMIT 1
);

-- 3.2 按钮：认证审核（通过 / 驳回）
INSERT INTO `system_menu`
  (`name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`,
   `component_name`, `status`, `visible`, `keep_alive`, `always_show`,
   `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT '认证审核', 'member:org-cert:review', 3, 1, @cert_page_id,
       '', '', NULL, NULL, 0, b'1', b'1', b'1',
       '', NOW(), '', NOW(), b'0'
  FROM DUAL
 WHERE @cert_page_id IS NOT NULL
   AND NOT EXISTS (
     SELECT 1 FROM (SELECT `id` FROM `system_menu`
                      WHERE `permission` = 'member:org-cert:review') AS existed
   );

SET @cert_review_id = (
  SELECT `id` FROM `system_menu`
   WHERE `permission` = 'member:org-cert:review' AND `deleted` = b'0'
   ORDER BY `id` LIMIT 1
);

-- 3.3 角色授权：跟随「企业管理」页面已授权角色（避免 008 confirm-paid 的漏授问题）
SET @org_page_id = (
  SELECT `id` FROM `system_menu`
   WHERE `permission` = 'member:org:query' AND `deleted` = b'0'
   ORDER BY `id` LIMIT 1
);

INSERT INTO `system_role_menu`
  (`role_id`, `menu_id`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`)
SELECT parent_acl.`role_id`, @cert_page_id, 'deploy', NOW(), 'deploy', NOW(), b'0',
       parent_acl.`tenant_id`
  FROM (
    SELECT `role_id`, `tenant_id`
      FROM `system_role_menu`
     WHERE `menu_id` = @org_page_id AND `deleted` = b'0'
  ) AS parent_acl
  LEFT JOIN `system_role_menu` AS existed
    ON existed.`role_id` = parent_acl.`role_id`
   AND existed.`menu_id` = @cert_page_id
   AND existed.`deleted` = b'0'
 WHERE @cert_page_id IS NOT NULL
   AND existed.`id` IS NULL;

INSERT INTO `system_role_menu`
  (`role_id`, `menu_id`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`)
SELECT parent_acl.`role_id`, @cert_review_id, 'deploy', NOW(), 'deploy', NOW(), b'0',
       parent_acl.`tenant_id`
  FROM (
    SELECT `role_id`, `tenant_id`
      FROM `system_role_menu`
     WHERE `menu_id` = @org_page_id AND `deleted` = b'0'
  ) AS parent_acl
  LEFT JOIN `system_role_menu` AS existed
    ON existed.`role_id` = parent_acl.`role_id`
   AND existed.`menu_id` = @cert_review_id
   AND existed.`deleted` = b'0'
 WHERE @cert_review_id IS NOT NULL
   AND existed.`id` IS NULL;

-- ---------------------------------------------------------------------------
-- 自检：
--   SELECT id, name, permission, type, parent_id FROM system_menu
--    WHERE permission LIKE 'member:org-cert:%' AND deleted = b'0';   -- 期望 2 行
--   SELECT role_id, menu_id FROM system_role_menu
--    WHERE menu_id IN (SELECT id FROM system_menu WHERE permission LIKE 'member:org-cert:%');
-- ---------------------------------------------------------------------------
