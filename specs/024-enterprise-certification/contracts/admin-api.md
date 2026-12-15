# 管理端接口契约（024 个人用户企业认证）

> 前缀：**只走 `/admin-api`**（宪法）。统一响应 `{ code, data, msg }`；分页 `data = { list, total }`。
> 所有接口都标 `@PreAuthorize`；两个权限串必须同时登记进 `system_menu`（`053` 迁移 SQL），
> 并复制「企业管理」已授权角色，避免「菜单在、角色没授权、按钮不显示」。

---

## 1. `GET /member/org/certification/page` —— 认证申请分页

权限：`member:org-cert:query`

| 参数 | 必填 | 说明 |
|---|---|---|
| `pageNo` / `pageSize` | 是 | 分页 |
| `status` | 否 | 0 待审核 / 1 已通过 / 2 已驳回 |
| `keyword` | 否 | 企业名称 / 统一社会信用代码 / 申请人昵称 / 申请人手机号，模糊匹配 |

```jsonc
{
  "code": 0,
  "data": {
    "list": [{
      "id": 21,
      "memberId": 1001,
      "memberNickname": "张三",
      "memberMobile": "138****8000",
      "enterpriseName": "南京路桥机械有限公司",
      "creditCode": "91320104660690975E",
      "contactName": "张三",
      "contactMobile": "13800138000",
      "status": 0,
      "orgId": null,
      "reviewerId": null,
      "reviewerNickname": null,
      "reviewTime": null,
      "rejectReason": null,
      "createTime": "2026-12-14T15:30:00+08:00"
    }],
    "total": 1
  },
  "msg": ""
}
```

> 会员昵称与脱敏手机号**一次批量查询**填充，禁止 N+1；`contactMobile` 是申请人主动提交的联系电话，
> 供运营核对，完整展示；`memberMobile` 沿用企业列表的脱敏口径。
> 排序：`create_time DESC, id DESC`。

---

## 2. `GET /member/org/certification/get?id=21` —— 认证申请详情

权限：`member:org-cert:query`

返回与分页项同构的单个对象；不存在时 `MEMBER_ORG_CERT_NOT_FOUND`。

---

## 3. `POST /member/org/certification/approve` —— 审核通过

权限：`member:org-cert:review`（独立于查询）

```jsonc
{ "id": 21 }
```

**服务端行为**（同一事务，见 data-model §5）：

1. 锁定申请行，校验 `status = 0`；
2. 锁定申请人会员行，校验会员存在；
3. 校验申请人**当前不属于任何企业**；
4. 校验不存在同名或同统一社会信用代码的**未删除**企业；
5. 新建企业主体（名称、信用代码）、写入申请人为唯一 OWNER；
6. 申请置为已通过，写 `org_id` / `reviewer_id` / `review_time`（条件更新）。

**响应**：

```jsonc
{ "code": 0, "data": { "orgId": 88 }, "msg": "" }
```

**错误码**：

| 错误码 | 场景 |
|---|---|
| `MEMBER_ORG_CERT_NOT_FOUND` | 申请不存在 |
| `MEMBER_ORG_CERT_STATUS_NOT_PENDING` | 已通过 / 已驳回，不能再次审核 |
| `MEMBER_ORG_CERT_APPLICANT_NOT_FOUND` | 申请人会员不存在 |
| `MEMBER_ORG_CERT_APPLICANT_IN_ORG` | 申请人已加入其他企业 |
| `MEMBER_ORG_CERT_ORG_EXISTS` | 已存在同名或同统一社会信用代码的企业 |

> 任一失败都不创建企业、不写成员关系；重复通过返回 `MEMBER_ORG_CERT_STATUS_NOT_PENDING`。

---

## 4. `POST /member/org/certification/reject` —— 审核驳回

权限：`member:org-cert:review`

```jsonc
{ "id": 21, "reason": "统一社会信用代码与营业执照不一致，请核对后重新提交" }
```

**规则**：

- `reason` `trim` 后非空、长度 ≤ 500，否则 `MEMBER_ORG_CERT_REJECT_REASON_REQUIRED`；
- 只有 `status = 0` 可驳回，否则 `MEMBER_ORG_CERT_STATUS_NOT_PENDING`；
- 驳回只写申请行（`status = 2`、`reviewer_id`、`review_time`、`reject_reason`），
  **不创建 / 不修改任何企业数据**。

**响应**：`{ "code": 0, "data": true, "msg": "" }`

---

## 5. 菜单与权限登记（`053` SQL）

| 菜单 | 类型 | 权限 | 位置 |
|---|---|---|---|
| 企业认证审核 | 页面（含列表/详情查询） | `member:org-cert:query` | 软件管理（`/software`）下，sort 35，紧跟企业管理 |
| 认证审核 | 按钮（通过 / 驳回） | `member:org-cert:review` | 页面下 |

- 组件：`member/enterprise-cert/index`，`component_name = MemberEnterpriseCert`；
- ACL 跟随「企业管理」(`member:org:query`) 已授权角色复制 **两个** 权限，幂等；
- 执行后管理员需**重新登录**刷新菜单。
