-- ============================================================================
-- 056 精锐5 加密狗离线授权（026）
--
-- 内容：
--   1. maxlabel_dongle              锁档案
--   2. maxlabel_dongle_license      授权流水（只增不删）
--   3. maxlabel_dongle_bind_log     绑定/解绑/换绑日志
--   4. maxlabel_dongle_alert        异常告警
--   5. trade_order.maxlabel_dongle_id  加密狗授权订单快照
--   6. 菜单「加密狗管理 / 加密狗告警」（软件管理下）+ 权限点 + 角色授权
--
-- 执行：python scripts/apply_003_filter_dimension.py --file yudao-cloud/sql/mysql/056-dongle-offline-license.sql
-- 幂等：表 IF NOT EXISTS；加列 information_schema；菜单/权限 WHERE NOT EXISTS。
--
-- 回滚（先导出锁档案/流水/绑定日志/告警）：
--   DELETE FROM system_role_menu WHERE menu_id IN (
--     SELECT id FROM system_menu WHERE permission LIKE 'member:dongle:%');
--   DELETE FROM system_menu WHERE permission LIKE 'member:dongle:%';
--   ALTER TABLE trade_order DROP COLUMN maxlabel_dongle_id;
--   DROP TABLE IF EXISTS maxlabel_dongle_alert;
--   DROP TABLE IF EXISTS maxlabel_dongle_bind_log;
--   DROP TABLE IF EXISTS maxlabel_dongle_license;
--   DROP TABLE IF EXISTS maxlabel_dongle;
--   ⚠️ Virbox 平台上已签发的许可需在开发者中心人工清理/恢复。
-- ============================================================================

-- ---------------------------------------------------------------------------
-- 1. 锁档案
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `maxlabel_dongle` (
  `id`                        bigint       NOT NULL AUTO_INCREMENT COMMENT '编号',
  `lock_no`                   varchar(64)  NOT NULL COMMENT 'Virbox 外壳号（规范化：去空白、大写）',
  `owner_member_id`           bigint       NULL DEFAULT NULL COMMENT '绑定会员 member_user.id；NULL=未绑定',
  `status`                    tinyint      NOT NULL DEFAULT 0 COMMENT '状态：0 正常 1 停用 2 挂失',
  `edition`                   varchar(16)  NOT NULL DEFAULT 'enterprise' COMMENT '桌面端档位快照（加密狗=全部功能）',
  `start_time`                datetime     NULL DEFAULT NULL COMMENT '当前授权起点',
  `expire_time`               datetime     NULL DEFAULT NULL COMMENT '当前商城期望到期时间（排他，最后有效日次日 00:00）',
  `virbox_license_id`         varchar(128) NULL DEFAULT NULL COMMENT 'Virbox 许可标识（licGuid 等）',
  `virbox_template_id`        varchar(64)  NULL DEFAULT NULL COMMENT 'Virbox 模板/配置标识（留痕）',
  `sync_status`               tinyint      NOT NULL DEFAULT 0 COMMENT '同步状态：0 未同步 1 已同步 2 失败',
  `sync_time`                 datetime     NULL DEFAULT NULL COMMENT '最近成功同步时间',
  `sync_error`                varchar(255) NULL DEFAULT NULL COMMENT '最近同步失败原因（脱敏）',
  `last_report_time`          datetime     NULL DEFAULT NULL COMMENT '桌面端最近上报时间',
  `last_report_valid`         bit(1)       NULL DEFAULT NULL COMMENT '桌面端上报的锁内授权是否有效',
  `last_report_expire_time`   datetime     NULL DEFAULT NULL COMMENT '桌面端上报的锁内到期时间',
  `last_report_member_id`     bigint       NULL DEFAULT NULL COMMENT '桌面端上报时登录会员（来自令牌）',
  `last_report_app_version`   varchar(32)  NULL DEFAULT NULL COMMENT '桌面端上报版本',
  `last_refresh_time`         datetime     NULL DEFAULT NULL COMMENT '最近确认锁内到期已与商城一致的时间',
  `remark`                    varchar(255) NULL DEFAULT '' COMMENT '备注',
  `creator`                   varchar(64)  NULL DEFAULT '' COMMENT '创建者',
  `create_time`               datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater`                   varchar(64)  NULL DEFAULT '' COMMENT '更新者',
  `update_time`               datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted`                   bit(1)       NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id`                 bigint       NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_tenant_lock_no` (`tenant_id` ASC, `lock_no` ASC) USING BTREE,
  INDEX `idx_owner` (`tenant_id` ASC, `owner_member_id` ASC) USING BTREE,
  INDEX `idx_expire` (`tenant_id` ASC, `expire_time` ASC) USING BTREE,
  INDEX `idx_status` (`tenant_id` ASC, `status` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci
  COMMENT = 'MaxLabel 加密狗锁档案';

-- ---------------------------------------------------------------------------
-- 2. 授权流水（只增不删）
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `maxlabel_dongle_license` (
  `id`                    bigint       NOT NULL AUTO_INCREMENT COMMENT '编号',
  `dongle_id`             bigint       NOT NULL COMMENT '锁编号 maxlabel_dongle.id',
  `lock_no`               varchar(64)  NOT NULL COMMENT '锁号快照',
  `owner_member_id`       bigint       NULL DEFAULT NULL COMMENT '授权时绑定会员快照',
  `action`                tinyint      NOT NULL COMMENT '动作：1 首次授权 2 订单续费 3 管理端续费/调整 4 退款回滚',
  `period_months`         int          NULL DEFAULT NULL COMMENT '周期（自然月）；设置固定起止时可为空',
  `start_time`            datetime     NOT NULL COMMENT '本次授权生效起点',
  `end_time`              datetime     NOT NULL COMMENT '本次授权结束时间（排他）',
  `prev_start_time`       datetime     NULL DEFAULT NULL COMMENT '变更前起点',
  `prev_end_time`         datetime     NULL DEFAULT NULL COMMENT '变更前到期时间',
  `edition`               varchar(16)  NOT NULL DEFAULT 'enterprise' COMMENT '档位快照',
  `source_order_id`       bigint       NULL DEFAULT NULL COMMENT '来源订单编号',
  `source_order_item_id`  bigint       NULL DEFAULT NULL COMMENT '来源订单项编号（幂等键）',
  `source_order_no`       varchar(64)  NULL DEFAULT NULL COMMENT '来源订单号快照',
  `refunded`              bit(1)       NOT NULL DEFAULT b'0' COMMENT '是否已全额退款回滚',
  `sync_status`           tinyint      NOT NULL DEFAULT 0 COMMENT '同步状态：0 待同步 1 已同步 2 失败',
  `sync_time`             datetime     NULL DEFAULT NULL COMMENT '最近成功同步时间',
  `sync_error`            varchar(255) NULL DEFAULT NULL COMMENT '同步失败原因（脱敏）',
  `operator_id`           bigint       NULL DEFAULT NULL COMMENT '管理端操作人 system_users.id',
  `remark`                varchar(255) NULL DEFAULT '' COMMENT '备注/原因',
  `creator`               varchar(64)  NULL DEFAULT '' COMMENT '创建者',
  `create_time`           datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater`               varchar(64)  NULL DEFAULT '' COMMENT '更新者',
  `update_time`           datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted`               bit(1)       NOT NULL DEFAULT b'0' COMMENT '是否删除（不删除）',
  `tenant_id`             bigint       NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_source_item` (`tenant_id` ASC, `source_order_item_id` ASC) USING BTREE,
  INDEX `idx_dongle_time` (`tenant_id` ASC, `dongle_id` ASC, `create_time` ASC) USING BTREE,
  INDEX `idx_sync` (`tenant_id` ASC, `sync_status` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci
  COMMENT = 'MaxLabel 加密狗授权流水';

-- ---------------------------------------------------------------------------
-- 3. 绑定日志
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `maxlabel_dongle_bind_log` (
  `id`              bigint       NOT NULL AUTO_INCREMENT COMMENT '编号',
  `dongle_id`       bigint       NOT NULL COMMENT '锁编号',
  `lock_no`         varchar(64)  NOT NULL COMMENT '锁号快照',
  `action`          tinyint      NOT NULL COMMENT '动作：1 绑定 2 解绑 3 换绑',
  `from_member_id`  bigint       NULL DEFAULT NULL COMMENT '原会员',
  `to_member_id`    bigint       NULL DEFAULT NULL COMMENT '新会员',
  `operator_id`     bigint       NOT NULL COMMENT '操作管理员 system_users.id',
  `reason`          varchar(255) NULL DEFAULT '' COMMENT '原因',
  `creator`         varchar(64)  NULL DEFAULT '' COMMENT '创建者',
  `create_time`     datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater`         varchar(64)  NULL DEFAULT '' COMMENT '更新者',
  `update_time`     datetime     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted`         bit(1)       NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id`       bigint       NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_dongle_time` (`tenant_id` ASC, `dongle_id` ASC, `create_time` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci
  COMMENT = 'MaxLabel 加密狗绑定/换绑日志';

-- ---------------------------------------------------------------------------
-- 4. 异常告警
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `maxlabel_dongle_alert` (
  `id`              bigint        NOT NULL AUTO_INCREMENT COMMENT '编号',
  `dongle_id`       bigint        NULL DEFAULT NULL COMMENT '锁编号（未登记锁为空）',
  `lock_no`         varchar(64)   NOT NULL COMMENT '锁号',
  `owner_member_id` bigint        NULL DEFAULT NULL COMMENT '锁绑定会员（如有）',
  `alert_type`      varchar(32)   NOT NULL COMMENT '告警类型',
  `severity`        tinyint       NOT NULL DEFAULT 2 COMMENT '级别：1 提示 2 警告 3 严重',
  `detail`          varchar(1024) NULL DEFAULT '' COMMENT '详情（不含密钥与隐私）',
  `occur_count`     int           NOT NULL DEFAULT 1 COMMENT '发生次数（合并累加）',
  `first_time`      datetime      NOT NULL COMMENT '首次发生时间',
  `last_time`       datetime      NOT NULL COMMENT '最近发生时间',
  `status`          tinyint       NOT NULL DEFAULT 0 COMMENT '状态：0 待处理 1 已处理 2 已忽略',
  `resolved_by`     bigint        NULL DEFAULT NULL COMMENT '处理人 system_users.id',
  `resolved_time`   datetime      NULL DEFAULT NULL COMMENT '处理时间',
  `resolve_remark`  varchar(255)  NULL DEFAULT '' COMMENT '处理备注',
  `auto_resolved`   bit(1)        NOT NULL DEFAULT b'0' COMMENT '是否系统自动收敛',
  `creator`         varchar(64)   NULL DEFAULT '' COMMENT '创建者',
  `create_time`     datetime      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater`         varchar(64)   NULL DEFAULT '' COMMENT '更新者',
  `update_time`     datetime      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted`         bit(1)        NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id`       bigint        NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_lock_type_status` (`tenant_id` ASC, `lock_no` ASC, `alert_type` ASC, `status` ASC) USING BTREE,
  INDEX `idx_status_time` (`tenant_id` ASC, `status` ASC, `last_time` ASC) USING BTREE,
  INDEX `idx_dongle` (`tenant_id` ASC, `dongle_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci
  COMMENT = 'MaxLabel 加密狗异常告警';

-- ---------------------------------------------------------------------------
-- 5. trade_order 增加 maxlabel_dongle_id（幂等）
-- ---------------------------------------------------------------------------
SET @col_exists = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
   WHERE TABLE_SCHEMA = DATABASE()
     AND TABLE_NAME = 'trade_order'
     AND COLUMN_NAME = 'maxlabel_dongle_id'
);
SET @sql = IF(@col_exists = 0,
  'ALTER TABLE `trade_order`
     ADD COLUMN `maxlabel_dongle_id` bigint NULL DEFAULT NULL
       COMMENT ''加密狗编号（加密狗授权订单快照；非加密狗订单为 NULL）''
       AFTER `maxlabel_org_id`',
  'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @idx_exists = (
  SELECT COUNT(*) FROM information_schema.STATISTICS
   WHERE TABLE_SCHEMA = DATABASE()
     AND TABLE_NAME = 'trade_order'
     AND INDEX_NAME = 'idx_maxlabel_dongle_id'
);
SET @sql = IF(@idx_exists = 0,
  'ALTER TABLE `trade_order`
     ADD INDEX `idx_maxlabel_dongle_id` (`tenant_id` ASC, `maxlabel_dongle_id` ASC) USING BTREE',
  'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------------
-- 6. 菜单 / 权限
-- ---------------------------------------------------------------------------
SET @software_menu_id = (
  SELECT `id` FROM `system_menu`
   WHERE `name` = '软件管理' AND `path` = '/software' AND `parent_id` = 0 AND `deleted` = b'0'
   ORDER BY `id` LIMIT 1
);

-- 6.1 页面：加密狗管理
INSERT INTO `system_menu`
  (`name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`,
   `component_name`, `status`, `visible`, `keep_alive`, `always_show`,
   `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT '加密狗管理', 'member:dongle:query', 2, 60, @software_menu_id,
       'dongle', 'ep:key', 'member/dongle/index', 'MemberDongle', 0, b'1', b'0', b'1',
       '', NOW(), '', NOW(), b'0'
  FROM DUAL
 WHERE @software_menu_id IS NOT NULL
   AND NOT EXISTS (
     SELECT 1 FROM (SELECT `id` FROM `system_menu`
                      WHERE `permission` = 'member:dongle:query') AS existed
   );

SET @dongle_page_id = (
  SELECT `id` FROM `system_menu`
   WHERE `permission` = 'member:dongle:query' AND `deleted` = b'0'
   ORDER BY `id` LIMIT 1
);

INSERT INTO `system_menu`
  (`name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`,
   `component_name`, `status`, `visible`, `keep_alive`, `always_show`,
   `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT '加密狗登记', 'member:dongle:create', 3, 1, @dongle_page_id,
       '', '', NULL, NULL, 0, b'1', b'1', b'1',
       '', NOW(), '', NOW(), b'0'
  FROM DUAL
 WHERE @dongle_page_id IS NOT NULL
   AND NOT EXISTS (
     SELECT 1 FROM (SELECT `id` FROM `system_menu`
                      WHERE `permission` = 'member:dongle:create') AS existed
   );

INSERT INTO `system_menu`
  (`name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`,
   `component_name`, `status`, `visible`, `keep_alive`, `always_show`,
   `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT '加密狗修改', 'member:dongle:update', 3, 2, @dongle_page_id,
       '', '', NULL, NULL, 0, b'1', b'1', b'1',
       '', NOW(), '', NOW(), b'0'
  FROM DUAL
 WHERE @dongle_page_id IS NOT NULL
   AND NOT EXISTS (
     SELECT 1 FROM (SELECT `id` FROM `system_menu`
                      WHERE `permission` = 'member:dongle:update') AS existed
   );

INSERT INTO `system_menu`
  (`name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`,
   `component_name`, `status`, `visible`, `keep_alive`, `always_show`,
   `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT '加密狗授权', 'member:dongle:grant', 3, 3, @dongle_page_id,
       '', '', NULL, NULL, 0, b'1', b'1', b'1',
       '', NOW(), '', NOW(), b'0'
  FROM DUAL
 WHERE @dongle_page_id IS NOT NULL
   AND NOT EXISTS (
     SELECT 1 FROM (SELECT `id` FROM `system_menu`
                      WHERE `permission` = 'member:dongle:grant') AS existed
   );

-- 6.2 页面：加密狗告警
INSERT INTO `system_menu`
  (`name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`,
   `component_name`, `status`, `visible`, `keep_alive`, `always_show`,
   `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT '加密狗告警', 'member:dongle:alert:query', 2, 61, @software_menu_id,
       'dongle-alert', 'ep:warning', 'member/dongle/alert/index', 'MemberDongleAlert', 0, b'1', b'0', b'1',
       '', NOW(), '', NOW(), b'0'
  FROM DUAL
 WHERE @software_menu_id IS NOT NULL
   AND NOT EXISTS (
     SELECT 1 FROM (SELECT `id` FROM `system_menu`
                      WHERE `permission` = 'member:dongle:alert:query') AS existed
   );

SET @dongle_alert_page_id = (
  SELECT `id` FROM `system_menu`
   WHERE `permission` = 'member:dongle:alert:query' AND `deleted` = b'0'
   ORDER BY `id` LIMIT 1
);

INSERT INTO `system_menu`
  (`name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`,
   `component_name`, `status`, `visible`, `keep_alive`, `always_show`,
   `creator`, `create_time`, `updater`, `update_time`, `deleted`)
SELECT '告警处理', 'member:dongle:alert:handle', 3, 1, @dongle_alert_page_id,
       '', '', NULL, NULL, 0, b'1', b'1', b'1',
       '', NOW(), '', NOW(), b'0'
  FROM DUAL
 WHERE @dongle_alert_page_id IS NOT NULL
   AND NOT EXISTS (
     SELECT 1 FROM (SELECT `id` FROM `system_menu`
                      WHERE `permission` = 'member:dongle:alert:handle') AS existed
   );

-- 6.3 角色授权：跟随「企业管理」页面已授权角色（含按钮）
SET @org_page_id = (
  SELECT `id` FROM `system_menu`
   WHERE `permission` = 'member:org:query' AND `deleted` = b'0'
   ORDER BY `id` LIMIT 1
);

INSERT INTO `system_role_menu`
  (`role_id`, `menu_id`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`)
SELECT parent_acl.`role_id`, m.`id`, 'deploy', NOW(), 'deploy', NOW(), b'0', parent_acl.`tenant_id`
  FROM (
    SELECT `role_id`, `tenant_id`
      FROM `system_role_menu`
     WHERE `menu_id` = @org_page_id AND `deleted` = b'0'
  ) AS parent_acl
  CROSS JOIN (
    SELECT `id` FROM `system_menu`
     WHERE `permission` IN ('member:dongle:query', 'member:dongle:create', 'member:dongle:update',
                            'member:dongle:grant', 'member:dongle:alert:query', 'member:dongle:alert:handle')
       AND `deleted` = b'0'
  ) AS m
  LEFT JOIN `system_role_menu` AS existed
    ON existed.`role_id` = parent_acl.`role_id`
   AND existed.`menu_id` = m.`id`
   AND existed.`deleted` = b'0'
 WHERE @org_page_id IS NOT NULL
   AND @dongle_page_id IS NOT NULL
   AND @dongle_alert_page_id IS NOT NULL
   AND existed.`id` IS NULL;
