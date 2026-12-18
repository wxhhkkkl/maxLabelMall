# Data Model：026 精锐5 加密狗离线授权

> 数据库：MySQL 8.0；所有业务表沿用 yudao 约定列：
> `creator` / `create_time` / `updater` / `update_time` / `deleted` / `tenant_id`，
> 主键 `id bigint AUTO_INCREMENT`。迁移脚本：`sql/mysql/056-dongle-offline-license.sql`（幂等）。

## 1. 新增表

### 1.1 `maxlabel_dongle` — 加密狗锁档案

| 列 | 类型 | 空 | 默认 | 说明 |
|---|---|---|---|---|
| `id` | bigint | 否 | 自增 | 编号 |
| `lock_no` | varchar(64) | 否 | | Virbox 外壳号（规范化：去空白、大写；字母/数字 1~64 位，当前锁为 12 位如 `A7F900000001`，不强制 12 位），唯一 |
| `owner_member_id` | bigint | 是 | NULL | 绑定会员 `member_user.id`；NULL = 未绑定（库存/待发） |
| `status` | tinyint | 否 | 0 | 0 正常 / 1 停用 / 2 挂失 |
| `edition` | varchar(16) | 否 | 'enterprise' | 桌面端档位快照（加密狗 = 全部功能，默认 enterprise；仅展示/留痕） |
| `start_time` | datetime | 是 | NULL | 当前授权起点（首次授权/重新起算时间） |
| `expire_time` | datetime | 是 | NULL | 当前商城期望到期时间（排他：最后有效日次日 00:00，展示为前一日） |
| `virbox_license_id` | varchar(128) | 是 | NULL | Virbox 侧许可/模板实例标识（若 OpenAPI 返回） |
| `virbox_template_id` | varchar(64) | 是 | NULL | 使用的 Virbox 销售模板编号（配置默认值落档） |
| `sync_status` | tinyint | 否 | 0 | 0 未同步 / 1 已同步 / 2 同步失败 |
| `sync_time` | datetime | 是 | NULL | 最近一次成功同步时间 |
| `sync_error` | varchar(255) | 是 | NULL | 最近一次同步失败原因（脱敏，不含密钥） |
| `last_report_time` | datetime | 是 | NULL | 桌面端最近一次上报时间 |
| `last_report_valid` | bit(1) | 是 | NULL | 桌面端上报的锁内授权是否有效 |
| `last_report_expire_time` | datetime | 是 | NULL | 桌面端上报的锁内到期时间 |
| `last_report_member_id` | bigint | 是 | NULL | 桌面端上报时登录会员（来自令牌，非请求体） |
| `last_report_app_version` | varchar(32) | 是 | NULL | 桌面端上报版本 |
| `last_refresh_time` | datetime | 是 | NULL | 最近一次上报确认锁内到期时间已与商城一致的时间 |
| `remark` | varchar(255) | 是 | '' | 备注 |
| `creator` / `create_time` / `updater` / `update_time` / `deleted` / `tenant_id` | 沿用约定 | | | |

索引：

- `UNIQUE uk_tenant_lock_no (tenant_id, lock_no)`
- `INDEX idx_owner (tenant_id, owner_member_id)`
- `INDEX idx_expire (tenant_id, expire_time)`
- `INDEX idx_status (tenant_id, status)`

约束/口径：

- `owner_member_id` 为 NULL 时不可下单、不可产生客户权益；锁状态 1/2 不可下单。
- `expire_time` 为空表示未授权；列表/告警把「已授权且已过期」与「未授权」区分展示。
- 不使用唯一索引防并发续期 —— 续期使用 `SELECT ... FOR UPDATE` 锁定该行（见 §4）。

### 1.2 `maxlabel_dongle_license` — 加密狗授权流水（只增不删）

| 列 | 类型 | 空 | 默认 | 说明 |
|---|---|---|---|---|
| `id` | bigint | 否 | 自增 | 编号 |
| `dongle_id` | bigint | 否 | | 关联 `maxlabel_dongle.id` |
| `lock_no` | varchar(64) | 否 | | 锁号快照 |
| `owner_member_id` | bigint | 是 | NULL | 授权时绑定会员快照 |
| `action` | tinyint | 否 | | 1 首次授权 / 2 订单续费 / 3 管理端续费或调整 / 4 退款回滚 |
| `period_months` | int | 是 | NULL | 周期（自然月）；设置固定起止时可为空 |
| `start_time` | datetime | 否 | | 本次授权生效起点 |
| `end_time` | datetime | 否 | | 本次授权结束时间（排他） |
| `prev_start_time` | datetime | 是 | NULL | 变更前起点 |
| `prev_end_time` | datetime | 是 | NULL | 变更前到期时间 |
| `edition` | varchar(16) | 否 | 'enterprise' | 档位快照 |
| `source_order_id` | bigint | 是 | NULL | 来源订单编号（管理端直接调整时为空） |
| `source_order_item_id` | bigint | 是 | NULL | 来源订单项编号（幂等键；可空） |
| `source_order_no` | varchar(64) | 是 | NULL | 来源订单号快照 |
| `refunded` | bit(1) | 否 | b'0' | 该笔是否已被全额退款回滚 |
| `sync_status` | tinyint | 否 | 0 | 0 待同步 / 1 已同步 / 2 失败 |
| `sync_time` | datetime | 是 | NULL | 最近一次成功同步时间 |
| `sync_error` | varchar(255) | 是 | NULL | 同步失败原因（脱敏） |
| `operator_id` | bigint | 是 | NULL | 管理端操作人 `system_users.id`（订单发放为空） |
| `remark` | varchar(255) | 是 | '' | 备注/调整原因/退款原因 |
| `creator` / `create_time` / `updater` / `update_time` / `deleted` / `tenant_id` | 沿用约定 | | | |

索引：

- `UNIQUE uk_source_item (tenant_id, source_order_item_id)` —— 订单项幂等（NULL 可重复）
- `INDEX idx_dongle_time (tenant_id, dongle_id, create_time)`
- `INDEX idx_sync (tenant_id, sync_status)`

口径：

- 退款回滚不修改旧流水数值，而是新增 `action=4` 的回滚流水，并把被回滚的原流水 `refunded=1`。
- 「最近一笔未退款授权」= 该锁 `action IN (1,2,3)` 且 `refunded=0` 中 `id` 最大且非回滚记录
  （若为管理端设置固定起止，仍视为一笔授权，可回滚到最后一次变更前的 `prev_*`）。
- 若某次续费覆盖在已有到期日之后，`start_time/end_time` 记录新计算后的完整有效期与来源周期，
  `prev_*` 记录变更前值；到期时间计算口径见 spec FR-643。

### 1.3 `maxlabel_dongle_bind_log` — 绑定/解绑/换绑日志

| 列 | 类型 | 空 | 默认 | 说明 |
|---|---|---|---|---|
| `id` | bigint | 否 | 自增 | 编号 |
| `dongle_id` | bigint | 否 | | 关联锁档案 |
| `lock_no` | varchar(64) | 否 | | 锁号快照 |
| `action` | tinyint | 否 | | 1 绑定 / 2 解绑 / 3 换绑 |
| `from_member_id` | bigint | 是 | NULL | 原会员 |
| `to_member_id` | bigint | 是 | NULL | 新会员 |
| `operator_id` | bigint | 否 | | 操作管理员 `system_users.id` |
| `reason` | varchar(255) | 是 | '' | 原因 |
| `creator` / `create_time` / `updater` / `update_time` / `deleted` / `tenant_id` | 沿用约定 | | | |

索引：`INDEX idx_dongle_time (tenant_id, dongle_id, create_time)`。
用途：审计与 FR-647 频繁换绑判定（统计窗口内 `action IN (1,3)` 次数）。

### 1.4 `maxlabel_dongle_alert` — 加密狗异常告警

| 列 | 类型 | 空 | 默认 | 说明 |
|---|---|---|---|---|
| `id` | bigint | 否 | 自增 | 编号 |
| `dongle_id` | bigint | 是 | NULL | 关联锁档案（未登记锁时为空） |
| `lock_no` | varchar(64) | 否 | | 锁号 |
| `owner_member_id` | bigint | 是 | NULL | 锁绑定会员（如有） |
| `alert_type` | varchar(32) | 否 | | 见下方枚举 |
| `severity` | tinyint | 否 | 2 | 1 提示 / 2 警告 / 3 严重 |
| `detail` | varchar(1024) | 是 | '' | 详情（含商城值、上报值、失败原因；不含密钥与客户隐私） |
| `occur_count` | int | 否 | 1 | 发生次数（合并累加） |
| `first_time` | datetime | 否 | | 首次发生时间 |
| `last_time` | datetime | 否 | | 最近发生时间 |
| `status` | tinyint | 否 | 0 | 0 待处理 / 1 已处理 / 2 已忽略 |
| `resolved_by` | bigint | 是 | NULL | 处理人 `system_users.id` |
| `resolved_time` | datetime | 是 | NULL | 处理时间 |
| `resolve_remark` | varchar(255) | 是 | '' | 处理备注 |
| `auto_resolved` | bit(1) | 否 | b'0' | 是否由系统自动收敛（区分人工处理） |
| `creator` / `create_time` / `updater` / `update_time` / `deleted` / `tenant_id` | 沿用约定 | | | |

`alert_type` 枚举：

| 值 | 含义 | 默认级别 | 来源 |
|---|---|---|---|
| `UNKNOWN_DONGLE` | 未登记锁上报 | 2 | 心跳上报 |
| `DISABLED_DONGLE_USED` | 停用/挂失锁仍有效/在使用 | 3 | 心跳上报 |
| `LICENSE_MISMATCH` | 锁内到期/有效性与商城不一致（超过宽限） | 2 | 心跳上报 |
| `MULTI_ACCOUNT` | 上报登录会员非绑定会员 / 多账号使用 | 2 | 心跳上报 |
| `REBIND_FREQUENT` | 频繁换绑 | 2 | 绑定操作 |
| `EXPIRING_SOON` | 到期前提醒 | 1 | 定时任务/C 端读取 |
| `REFRESH_OVERDUE` | 续期后超期未刷新 | 2 | 定时任务/心跳上报 |
| `SYNC_FAILED` | Virbox 下发/收回失败 | 3 | 同步服务 |

索引：

- `INDEX idx_lock_type_status (tenant_id, lock_no, alert_type, status)`
- `INDEX idx_status_time (tenant_id, status, last_time)`
- `INDEX idx_dongle (tenant_id, dongle_id)`

合并口径：同一 `(tenant_id, lock_no, alert_type)` 且 `status = 0` 的告警只保留一条，
再次触发时 `occur_count + 1`、刷新 `last_time/detail/severity`；若已有 `status = 1/2`
历史记录，则新建一条待处理告警，历史保留。

## 2. 既有表变更

### 2.1 `maxlabel_subscription_plan`

- `scope` 语义扩展：新增 `3 加密狗`（枚举 `MaxLabelSubscriptionScopeEnum.DONGLE(3, "加密狗")`）。
- 无需 DDL（列类型足以容纳 3）；管理端计划表单/查询筛选支持该选项。
- 加密狗计划的商品 MUST 不出现在公开商城；沿用「被计划引用的 SPU 不公开」的过滤逻辑并
  补齐 scope=3 分支（实施前核实并补测试）。

### 2.2 `trade_order`

- 新增列 `maxlabel_dongle_id bigint NULL COMMENT '加密狗编号（加密狗授权订单快照）'`。
- 授权订单判定追加：`maxlabel_subscription = 1 OR maxlabel_org_id IS NOT NULL OR maxlabel_dongle_id IS NOT NULL`。
- 迁移脚本用 `information_schema.columns` 幂等加列（参考 023）。

## 3. 既有能力复用（无需新表）

- 会员、地址、订单、支付、发票、售后、代客下单、操作日志、XXL-Job 全部复用。
- 加密狗授权**不写** `member_subscription` / `maxlabel_org_license` / `maxlabel_org_seat`，
  不影响 `/member/subscription/get` 返回的会员版本。
- 商品/SKU/价格复用 `product_spu` / `product_sku`；授权商品计划复用
  `maxlabel_subscription_plan` 的后台管理与 `product/subscription-plan` 的查询能力，
  新增 C 端加密狗计划列表接口。

## 4. 并发与一致性

- **授权/续期/调整**：事务内 `SELECT ... FROM maxlabel_dongle WHERE id = ? FOR UPDATE`
  锁住锁档案行 → 计算新到期时间 → 写流水 → 更新档案 → 提交；提交后调用 Virbox（失败只更新
  同步状态与告警，不回滚已提交的商城授权）。
- **订单发放幂等**：先按 `(tenant_id, source_order_item_id)` 查流水；同时唯一索引兜底，
  捕获 `DuplicateKeyException` 视为已发放。
- **支付回调**：沿用现有订单支付事务；`afterPayOrder` 对加密狗计划走独立分支，只处理一次。
- **退款回滚**：锁定锁档案行，校验目标流水是该锁最近一笔未退款授权；更新原流水
  `refunded=1`、写回滚流水、恢复 `expire_time = prev_end_time`（首笔退回到空/未授权），
  提交后重新下发 Virbox。
- **定时任务**：扫描类任务基于状态与时间条件查询，重复执行结果一致；告警合并用
  唯一条件查询 + 事务内更新，避免重复行。

## 5. 迁移与回滚（概要）

- 执行 `sql/mysql/056-dongle-offline-license.sql`：4 张新表 + `trade_order.maxlabel_dongle_id`
  + 菜单/权限点（幂等）。
- 回滚见 `quickstart.md`：三端回退 + 停用/删除 `member:dongle:%` 菜单与权限 + 导出后
  删除新表与列；Virbox 平台已签发的锁许可需在 Virbox 开发者中心人工清理/恢复。
