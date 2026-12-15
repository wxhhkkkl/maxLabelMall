# 数据模型（024 个人用户企业认证）

**一句话**：新增 **1 张表** `maxlabel_org_certification`，给 `maxlabel_org` 加 **1 列**
`credit_code`。`member_user`、`maxlabel_org_member`、授权批次、席位与订单结构**不改**。

所有新表带 `tenant_id`、`creator/create_time/updater/update_time/deleted`（`BaseDO` 约定），
时间语义统一 **Asia/Shanghai**。迁移脚本：`yudao-cloud/sql/mysql/053-enterprise-certification.sql`。

---

## 1. `maxlabel_org_certification` —— 企业认证申请（新增）

> 一次提交一行；审核动作只改本行，不覆盖历史。`org_id` 在通过时回写，
> 用来回答「这家企业来自哪次认证」。

```sql
CREATE TABLE IF NOT EXISTS `maxlabel_org_certification` (
  `id`              bigint       NOT NULL AUTO_INCREMENT COMMENT '编号',
  `member_id`       bigint       NOT NULL COMMENT '申请人，关联 member_user.id',
  `enterprise_name` varchar(128) NOT NULL COMMENT '企业名称（提交时去首尾空格）',
  `credit_code`     varchar(32)  NOT NULL COMMENT '统一社会信用代码（18 位，保存大写）',
  `contact_name`    varchar(64)  NOT NULL COMMENT '联系人姓名（2026-12-15 起选填，空值存空串）',
  `contact_mobile`  varchar(20)  NOT NULL COMMENT '联系人手机号（历史字段；2026-12-15 起不再收集，新申请存空串）',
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
) COMMENT = 'MaxLabel 企业认证申请';
```

**约束与口径**：

- 同一会员**同一时刻最多一条 `status = 0`**；由服务层锁 `member_user` 行保证（R2）。
- `status = 1` 时 `org_id`、`reviewer_id`、`review_time` 必须非空；
  `status = 2` 时 `reviewer_id`、`review_time`、`reject_reason` 必须非空。
- `status = 1` 后不再变更；`status = 2` 后不可再审核，重新提交生成**新行**。
- `deleted` 保留，不做物理删除；本期没有删除入口。

---

## 2. `maxlabel_org` —— 企业主体（加列）

```sql
ALTER TABLE `maxlabel_org`
  ADD COLUMN `credit_code` varchar(32) NULL DEFAULT NULL
    COMMENT '统一社会信用代码（企业认证通过时写入；存量企业可空）'
    AFTER `name`;

ALTER TABLE `maxlabel_org`
  ADD INDEX `idx_credit_code` (`tenant_id` ASC, `credit_code` ASC) USING BTREE;
```

**约束**：

- `credit_code` **不做唯一键**：存量企业为空、现实存在同一集团多主体共用信息等情形。
- 判重只在审核通过时执行，规则见 R3。
- 运营手工创建 / 修改企业的现有表单**本期不动**，`credit_code` 仅由认证通过写入。

---

## 3. 状态机

```text
             提交（未被拦截）
   [无记录] ───────────────► 待审核(0)
                               │
                    ┌──────────┴──────────┐
                    │ 通过                │ 驳回（原因必填）
                    ▼                     ▼
                 已通过(1)             已驳回(2)
                    │                     │
                    │ 企业解散（Q83）      │ 修改资料重新提交
                    ▼                     ▼
             可重新提交认证            新一条待审核(0)
```

- `0 → 1`：写 `org_id` / `reviewer_id` / `review_time`，同一事务内创建企业与 OWNER。
- `0 → 2`：写 `reviewer_id` / `review_time` / `reject_reason`；不碰企业数据。
- `1 → 0`、`2 → 1` 等跨状态转换**不存在**；重新提交永远插入新行。
- 企业解散后，C 端按「当前无企业 + 最近一次已通过」显示可重新提交，**不改旧申请状态**。

---

## 4. 校验规则

| 字段 | 规则 | 错误码（新增 `1_004_020_xxx`） |
|---|---|---|
| 企业名称 | `trim` 后非空，长度 ≤ 128 | `MEMBER_ORG_CERT_NAME_REQUIRED` |
| 统一社会信用代码 | `trim` + 转大写；必须匹配 `^[0-9A-Z]{18}$` | `MEMBER_ORG_CERT_CREDIT_CODE_INVALID` |
| 联系人姓名 | 选填；`trim` 后长度 ≤ 64（空值存空串） | `MEMBER_ORG_CERT_CONTACT_TOO_LONG` |
| 联系人手机号 | 2026-12-15 起不再收集（历史字段，新申请存空串） | — |
| 待审核唯一 | 本人已有 `status = 0` 时拒绝 | `MEMBER_ORG_CERT_PENDING_EXISTS` |
| 已有企业 | 本人已在任一企业时拒绝提交 | `MEMBER_ORG_CERT_ALREADY_IN_ORG` |
| 审核状态 | 只有 `status = 0` 可审核；否则拒绝 | `MEMBER_ORG_CERT_STATUS_NOT_PENDING` |
| 通过判重 | 未删除企业中同名或同信用代码 | `MEMBER_ORG_CERT_ORG_EXISTS` |
| 通过时已有企业 | 申请人当前已属于其他企业 | `MEMBER_ORG_CERT_APPLICANT_IN_ORG` |
| 申请人不存在 | 通过时找不到会员 | `MEMBER_ORG_CERT_APPLICANT_NOT_FOUND` |
| 驳回原因 | `trim` 后非空，长度 ≤ 500 | `MEMBER_ORG_CERT_REJECT_REASON_REQUIRED` |

**判重查询**（审核通过前）：

```sql
SELECT id FROM maxlabel_org
 WHERE tenant_id = #{tenantId}
   AND deleted = 0
   AND (name = #{enterpriseName}
        OR (#{creditCode} IS NOT NULL AND credit_code = #{creditCode}))
 LIMIT 1;
```

---

## 5. 审核通过的原子动作

同一 `@Transactional` 内，顺序如下：

1. `SELECT ... FOR UPDATE` 锁定申请行；校验 `status = 0`；
2. 锁定申请人会员行（`member_user` `FOR UPDATE`）；校验会员存在；
3. 校验申请人当前不属于任何企业（`maxlabel_org_member` 无行）；
4. 判重企业名称 / 信用代码（未删除）；
5. 调用 `MaxLabelOrgService#createOrg(name, ownerMemberId, remark = "企业认证 #<申请编号>", creditCode)`；
6. 条件更新申请：`status = 1, org_id, reviewer_id, review_time`
   （`WHERE id = ? AND status = 0`，影响行数 0 则抛错回滚）。

任一步失败抛业务异常，事务回滚；不写任何企业或成员关系。

---

## 6. H2 测试表变更

`yudao-cloud/yudao-module-member/yudao-module-member-server/src/test/resources/sql/create_tables.sql`：

- `"maxlabel_org"` 增加 `"credit_code" varchar(32) DEFAULT NULL`；
- 新增 `"maxlabel_org_certification"`，字段与 MySQL 版一致（H2 用 `GENERATED BY DEFAULT AS IDENTITY`，
  `deleted bit NOT NULL DEFAULT FALSE`，索引可省略或在表内用 `UNIQUE` / `INDEX` 语法按既有风格补）。

---

## 7. 迁移与回滚

**迁移顺序**：唯一脚本 `053-enterprise-certification.sql`，幂等（`IF NOT EXISTS` /
`information_schema` 判断列与索引）。脚本同时完成：

- 建表与加列；
- 菜单「企业认证审核」（软件管理下，sort 35），页面权限 `member:org-cert:query`
  （同时覆盖列表与详情查询）；
- 按钮权限 `member:org-cert:review`（通过 / 驳回）；
- 复制「企业管理」(`member:org:query`) 已授权角色到新页面与按钮。

**回滚**：

1. 删除 `system_role_menu` 中两个新权限的授权行与菜单行；
2. `DROP TABLE maxlabel_org_certification`；
3. `ALTER TABLE maxlabel_org DROP COLUMN credit_code`；
4. 回退后端 / 管理端 / 门面站。

回滚会丢认证申请与已写入的信用代码，执行前先导出。
