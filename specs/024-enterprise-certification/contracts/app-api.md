# C 端接口契约（024 个人用户企业认证）

> 前缀：**只走 `/app-api`**（宪法）。统一响应 `{ code, data, msg }`。
> 所有接口都要求登录（`SecurityFrameworkUtils.getLoginUserId()`），**不接受前端传 memberId**；
> 只能读取与提交本人申请（FR-618）。

---

## 1. `GET /member/org/certification/get` —— 我的最近一次认证申请

**权限**：登录即可（无需额外权限点）

**请求**：无参数（会员编号取登录态）

**响应**（无记录时 `data = null`）：

```jsonc
{
  "code": 0,
  "data": {
    "id": 21,
    "enterpriseName": "南京路桥机械有限公司",
    "creditCode": "91320104660690975E",
    "contactName": "张三",
    "contactMobile": "",
    "status": 0,
    "orgId": null,
    "reviewTime": null,
    "rejectReason": null,
    "createTime": "2026-12-14T15:30:00+08:00"
  },
  "msg": ""
}
```

| 字段 | 说明 |
|---|---|
| `status` | 0 待审核 / 1 已通过 / 2 已驳回 |
| `orgId` | 通过后创建的企业编号；未通过为 `null` |
| `rejectReason` | 仅 `status = 2` 时有值 |
| `reviewTime` | 仅已审核时有值 |

> 页面还需调用既有 `GET /member/org/get` 判断**当前**企业归属：
> 已属于企业时优先显示「已是企业用户」，不看历史申请（R5）。

**行为**：按 `member_id` + `create_time DESC, id DESC` 取一条；没有返回 `null`。

---

## 2. `POST /member/org/certification/submit` —— 提交 / 重新提交认证

**权限**：登录即可

**请求**：

```jsonc
{
  "enterpriseName": "南京路桥机械有限公司",
  "creditCode": "91320104660690975e",
  "contactName": "张三"
}
```

> 2026-12-15 修订：`contactName` 改为**选填**；**不再收集 `contactMobile`**（请求中无需传，
> 服务端存空串；响应中的该字段仅保留历史数据兼容）。

**服务端校验**（全部在服务端执行，前端提示不替代）：

1. 企业名称 `trim` 后非空、长度 ≤ 128；
2. 信用代码 `trim` → **转大写** → 必须匹配 `^[0-9A-Z]{18}$`；
3. 联系人姓名选填：`trim` 后长度 ≤ 64（空值存空串）；
4. 会员当前**不属于任何企业**，否则 `MEMBER_ORG_CERT_ALREADY_IN_ORG`；
5. 会员**没有待审核申请**，否则 `MEMBER_ORG_CERT_PENDING_EXISTS`；
6. 会员存在（登录态已保证，仍以 `member_user` 查询兜底）。

**并发**：先锁 `member_user` 行，再执行 5~6 与插入；两个并发请求最多一条成功（SC-236）。

**响应**：

```jsonc
{ "code": 0, "data": 22, "msg": "" }   // data = 新申请编号
```

**错误码**（`1_004_020_xxx`）：

| 错误码 | 提示 |
|---|---|
| `MEMBER_ORG_CERT_NAME_REQUIRED` | 请填写企业名称 |
| `MEMBER_ORG_CERT_CREDIT_CODE_INVALID` | 统一社会信用代码应为 18 位数字或大写字母 |
| `MEMBER_ORG_CERT_CONTACT_TOO_LONG` | 联系人姓名不能超过 64 个字符 |
| `MEMBER_ORG_CERT_ALREADY_IN_ORG` | 你已是企业用户，无需重复认证 |
| `MEMBER_ORG_CERT_PENDING_EXISTS` | 已有待审核的认证申请，请耐心等待 |

> 重新提交**不修改旧行**：驳回后再次提交生成新申请（FR-630），C 端展示最近一条。

---

## 3. 页面状态约定（C 端）

认证页（`/account/enterprise-cert`）按以下顺序决定展示（R5）：

| 当前企业归属 | 最近申请 | 展示 |
|---|---|---|
| 属于某企业 | 任意 | 「已是企业用户」+ 企业名 / 角色 + 「进入企业中心」；**不展示表单** |
| 无 | 无 | 申请表单 |
| 无 | 待审核 | 提交摘要 + 「待审核」+ 提交时间；**不展示表单** |
| 无 | 已驳回 | 提交摘要 + 「已驳回」+ 原因 + 可编辑表单（预填上次内容） |
| 无 | 已通过（企业已解散） | 提示「原企业已解散，可重新认证」+ 表单 |

> 侧栏入口：`个人中心 → 账户资料 → 企业认证`（`AccountSidebar.vue`）。
> 企业中心在 `orgId` 为空时增加「企业认证」按钮，链接到本页；`了解企业授权` 保留。
