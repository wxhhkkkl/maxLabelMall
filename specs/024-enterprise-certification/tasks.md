---
description: "Task list for 024 个人用户企业认证"
---

# Tasks: 个人用户企业认证

**Input**: Design documents from `specs/024-enterprise-certification/`
**Prerequisites**: plan.md（必需）、spec.md（US76~US78）、research.md、data-model.md、contracts/

**Tests**: 宪法原则 I（测试先行，不可协商）→ 所有行为任务前必须有先失败的测试。
建表 / DO / 枚举本身无法「先红」（与 007/012 同一例外），对应任务显式注明。

**Organization**: 按用户故事分组；US76（提交）→ US77（通过）→ US78（驳回/重提）。

## Format: `[ID] [P?] [Story] Description`

- **[P]**: 不同文件、无未完成依赖，可并行
- **[Story]**: US76 / US77 / US78
- 每个任务带精确文件路径

---

## Phase 1: Setup（共享结构）

**Purpose**: SQL、测试表、枚举与错误码。完成后所有故事才有可落库的结构。

- [X] T001 新增 `yudao-cloud/sql/mysql/053-enterprise-certification.sql`：建 `maxlabel_org_certification`（字段/索引见 data-model §1）、给 `maxlabel_org` 加 `credit_code` 与 `idx_credit_code`、登记「企业认证审核」菜单（软件管理下 sort 35）与 `member:org-cert:query` / `member:org-cert:review`、复制「企业管理」ACL。**注**：建表/菜单无法先写失败测试，先落结构。
- [X] T002 [P] 更新 `yudao-cloud/yudao-module-member/yudao-module-member-server/src/test/resources/sql/create_tables.sql`：`maxlabel_org` 增加 `credit_code`，新增 `maxlabel_org_certification`（字段与 MySQL 版一致）。
- [X] T003 [P] 新增 `.../member-server/.../enums/org/MaxLabelOrgCertStatusEnum.java`（0 待审核 / 1 已通过 / 2 已驳回），并在 `yudao-module-member-api/.../enums/ErrorCodeConstants.java` 增加 data-model §4 的 11 个 `1_004_020_xxx` 错误码。

---

## Phase 2: Foundational（阻塞所有故事）

**Purpose**: 申请实体、Mapper、企业判重与 `createOrg` 重载。

### Tests first

- [X] T004 [P] 写 `yudao-cloud/yudao-module-member/yudao-module-member-server/src/test/java/cn/iocoder/yudao/module/member/dal/mysql/org/MaxLabelOrgCertMapperTest.java`：插入、按会员取最新一条（`create_time DESC, id DESC`）、按状态分页、`selectByIdForUpdate`、`WHERE id=? AND status=0` 条件更新。先运行确认失败。
- [X] T005 [P] 在 `.../service/org/MaxLabelOrgServiceTest.java` 增加测试：`createOrg(name, owner, remark, creditCode)` 写入信用代码；原三参方法仍可用且信用代码为空。先运行确认失败。
- [X] T006 [P] 在 `.../dal/mysql/org/MaxLabelOrgMapperTest.java`（新建）增加判重测试：同名命中、同信用代码命中、两者都不同不命中、软删除企业不命中、空信用代码不参与比较。先运行确认失败。

### Implementation

- [X] T007 [P] 新增 `.../dal/dataobject/org/MaxLabelOrgCertDO.java`（`@TableName("maxlabel_org_certification")`，字段与 data-model §1 一一对应，含 `orgId/reviewerId/reviewTime/rejectReason`）。
- [X] T008 [P] 新增 `.../dal/mysql/org/MaxLabelOrgCertMapper.java`：`selectPage(reqVO)`、`selectLatestByMemberId(memberId)`、`selectByIdForUpdate(id)`、`updateStatusToApproved(id, orgId, reviewerId, reviewTime)`、`updateStatusToRejected(id, reviewerId, reviewTime, reason)`（两个更新都带 `status = 0` 条件，返回影响行数）。
- [X] T009 在 `.../dal/dataobject/org/MaxLabelOrgDO.java` 增加 `creditCode`；在 `.../dal/mysql/org/MaxLabelOrgMapper.java` 增加 `selectFirstByNameOrCreditCode(name, creditCode)`（只查 `deleted = 0`）。
- [X] T010 修改 `.../service/org/MaxLabelOrgService.java` 与 `.../service/org/MaxLabelOrgServiceImpl.java`：新增 `createOrg(String name, Long ownerMemberId, String remark, String creditCode)`；原三参方法委托传 `null`；新方法写 `creditCode`（保持 `@Transactional`、`@LogRecord` 与原校验）。

**Checkpoint**: H2 建表与 Mapper / createOrg 测试全绿，可开始故事。

---

## Phase 3: User Story 1 - 个人会员提交认证申请（Priority: P1 · US76）

**Goal**: 未加入企业的会员在个人中心提交四项资料，得到「待审核」。
**Independent Test**: 新会员提交成功、重复提交/已属企业/非法字段全部被拒；侧栏与页面入口可用。

### Tests for US76 (REQUIRED)

- [X] T011 [P] [US76] 写 `.../service/org/MaxLabelOrgCertServiceImplTest.java` 的 submit 用例：成功插入待审核；二次提交 `MEMBER_ORG_CERT_PENDING_EXISTS`；已属于企业 `MEMBER_ORG_CERT_ALREADY_IN_ORG`；空名称/非法信用代码/非法手机号分别命中错误码；小写信用代码保存为大写；两次顺序调用模拟并发只成功一次。先运行确认失败。
- [X] T012 [P] [US76] 写 `.../controller/app/org/AppMemberOrgCertControllerTest.java`：`GET /member/org/certification/get` 返回本人最近一条（无记录为 null）；`POST .../submit` 取登录用户、忽略请求体里的 memberId；未登录被拒。先运行确认失败。
- [X] T013 [P] [US76] 写 `storefront/src/api/orgCert.spec.ts`：get/submit 的路径、方法与请求体字段。先运行确认失败。
- [X] T014 [P] [US76] 写 `storefront/src/views/EnterpriseCertView.spec.ts` 的前三态：无记录展示表单；待审核展示摘要且无表单；已属于企业展示「已是企业用户」且无表单。先运行确认失败。
- [X] T015 [P] [US76] 在 `storefront/src/components/AccountSidebar.spec.ts` 与 `storefront/src/views/EnterpriseCenterView.spec.ts` 增加断言：侧栏「企业认证」入口、企业中心空态出现认证按钮。先运行确认失败。

### Implementation for US76

- [X] T016 [US76] 新增 `.../service/org/MaxLabelOrgCertService.java` 与 `.../service/org/MaxLabelOrgCertServiceImpl.java`：`getLatestByMember(memberId)`、`submit(memberId, reqVO)`——校验（data-model §4 前 4 条 + 已有企业 + 待审核）→ `memberUserMapper.selectByIdForUpdate` → 插入；信用代码 `trim` 转大写。
- [X] T017 [US76] 新增 `.../controller/app/org/vo/AppMemberOrgCertSubmitReqVO.java`（`@NotBlank`/`@Mobile`/长度约束）与 `AppMemberOrgCertRespVO.java`；新增 `.../controller/app/org/AppMemberOrgCertController.java`（`GET /member/org/certification/get`、`POST /member/org/certification/submit`）。
- [X] T018 [P] [US76] 新增 `storefront/src/api/orgCert.ts`：类型与 `getMyEnterpriseCert()` / `submitEnterpriseCert()`。
- [X] T019 [US76] 新增 `storefront/src/views/EnterpriseCertView.vue`：五态页面（无记录 / 待审核 / 已驳回 / 已认证 / 已解散可重提），复用 `ml-card` / `ml-input` 样式；在 `storefront/src/router/index.ts` 增加 `account/enterprise-cert`（`requiresAuth`）；在 `storefront/src/components/AccountSidebar.vue` 的「账户资料」组加「企业认证」。
- [X] T020 [US76] 修改 `storefront/src/views/EnterpriseCenterView.vue`：`orgId` 为空时在「你还没有加入企业」区块增加「企业认证」按钮（链接认证页），保留「了解企业授权」。

**Checkpoint**: 提交链路可独立演示；后台尚未审核时页面停在待审核。

---

## Phase 4: User Story 2 - 运营审核通过，申请人成为企业用户（Priority: P1 · US77）

**Goal**: 运营在「软件管理 → 企业认证审核」通过申请；企业、OWNER、申请状态原子落库。
**Independent Test**: 通过一条合法申请 → 企业列表新增、OWNER 正确、申请已通过；同名/同信用代码/已属企业/重复通过全部被拒。

### Tests for US77 (REQUIRED)

- [X] T021 [P] [US77] 在 `.../service/org/MaxLabelOrgCertServiceImplTest.java` 增加 approve 用例：成功时企业 + OWNER + 申请三者在，并断言授权批次与有效席位均为 0（FR-625）；同名 `MEMBER_ORG_CERT_ORG_EXISTS`；同信用代码同码；申请人已加入其他企业 `MEMBER_ORG_CERT_APPLICANT_IN_ORG`；非待审核 `MEMBER_ORG_CERT_STATUS_NOT_PENDING`；申请人不存在；条件更新 0 行时回滚；软删除企业不拦。先运行确认失败。
- [X] T022 [P] [US77] 在 `.../controller/admin/orgcert/AdminMemberOrgCertControllerTest.java`（新建）增加 page/get/approve 用例：权限串、会员昵称/脱敏手机批量填充、响应字段、不存在申请。先运行确认失败。
- [X] T023 [P] [US77] 在 `yudao-cloud/yudao-ui/yudao-ui-admin-vue3/src/views/member/enterprise-cert/index.spec.ts`（新建）增加断言：状态映射、`offlineWaiting` 类条件（仅待审核出现通过/驳回）、权限指令、分页参数。先运行确认失败。

### Implementation for US77

- [X] T024 [US77] 在 `MaxLabelOrgCertServiceImpl` 实现 `approve(id, reviewerId)`：锁申请行 → 校验状态 → 锁会员行 → 校验未属企业 → 判重 → `MaxLabelOrgService#createOrg(..., creditCode)` → 条件更新申请；失败抛业务错回滚。
- [X] T025 [US77] 新增 `.../controller/admin/orgcert/AdminMemberOrgCertController.java` 与 `vo/AdminMemberOrgCertPageReqVO.java`、`AdminMemberOrgCertRespVO.java`：`GET /member/org/certification/page`、`GET /member/org/certification/get`、`POST /member/org/certification/approve`；`@PreAuthorize` 按契约；批量填充会员昵称与脱敏手机，禁止 N+1。
- [X] T026 [P] [US77] 新增 `yudao-cloud/yudao-ui/yudao-ui-admin-vue3/src/api/member/orgCert/index.ts`：分页/详情/通过类型与请求。
- [X] T027 [US77] 新增 `.../views/member/enterprise-cert/index.vue`：筛选（状态/关键字）、表格、详情弹窗、「通过」二次确认；只在待审核行展示审核按钮；`v-hasPermi="['member:org-cert:review']"`。

**Checkpoint**: US76 + US77 打通「提交 → 通过 → 企业中心可用」；通过后无授权/席位。

---

## Phase 5: User Story 3 - 驳回与重新提交（Priority: P2 · US78）

**Goal**: 运营填写原因驳回；申请人看到原因、修改后重新提交。
**Independent Test**: 驳回需原因、不建企业；重提生成新申请；重复驳回被拒。

### Tests for US78 (REQUIRED)

- [X] T028 [P] [US78] 在 `MaxLabelOrgCertServiceImplTest` 增加 reject 用例：原因为空/全空格命中 `MEMBER_ORG_CERT_REJECT_REASON_REQUIRED`；非待审核拒绝；驳回后企业数不变；驳回后重新提交成功且旧行保留。先运行确认失败。
- [X] T029 [P] [US78] 在 `AdminMemberOrgCertControllerTest` 增加 reject 用例：权限、请求体、响应。先运行确认失败。
- [X] T030 [P] [US78] 在 `EnterpriseCertView.spec.ts` 增加：已驳回展示原因、表单预填上次资料、重提调用 submit。先运行确认失败。
- [X] T031 [P] [US78] 在 `.../enterprise-cert/index.spec.ts` 增加：驳回弹窗原因必填、只有待审核可驳回。先运行确认失败。

### Implementation for US78

- [X] T032 [US78] 在 `MaxLabelOrgCertServiceImpl` 实现 `reject(id, reviewerId, reason)`：校验原因 → 锁行 → 条件更新为已驳回；不触碰企业。
- [X] T033 [US78] 在 `AdminMemberOrgCertController` 增加 `POST /member/org/certification/reject` 与 `vo/AdminMemberOrgCertReviewReqVO.java`（reason 必填）。
- [X] T034 [US78] 在管理端 `index.vue` 增加「驳回」弹窗（原因必填、二次确认）与 API 调用。
- [X] T035 [US78] 在 `EnterpriseCertView.vue` 实现已驳回态：展示原因、用最近申请预填表单、提交后切回待审核。

**Checkpoint**: 三条故事全部可用；驳回 → 重提闭环。

---

## Phase 6: Polish & 验证

- [X] T036 [P] 运行服务端测试：`mvn -pl yudao-module-member/yudao-module-member-server -am test`（注意 memory：必须带 `-am`，并先清 IDE 脏 class）。
- [X] T037 [P] 运行 `storefront` Vitest 与 `yudao-ui-admin-vue3` Vitest 的受影响用例。
- [ ] T038 按 `quickstart.md` 执行手工清单（提交 / 通过 / 四类拦截 / 驳回重提 / 解散后重认证）。**注意**：不要在未获所有者确认时执行生产 SQL 或发布。
- [X] T039 更新 `CLAUDE.md`：新增 024 特性索引（SQL 053、上线顺序、权限点、入口位置、回滚判据）。
- [X] T040 复核 spec / plan / data-model / contracts / tasks 的编号与口径一致（FR-613~630 / SC-230~236 / US76~78 / Q173~176）。

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup（Phase 1）**：无依赖，先做 T001~T003。
- **Foundational（Phase 2）**：依赖 Setup；T007~T010 依赖 T004~T006 的失败测试；完成后三条故事才能开始。
- **US76（Phase 3）**：依赖 Phase 2；是 US77 / US78 的数据来源。
- **US77（Phase 4）**：依赖 Phase 2；可用种子申请独立测试，但完整演示依赖 US76。
- **US78（Phase 5）**：依赖 Phase 2；与 US77 共用审核 Service / 页面，建议在 US77 之后。
- **Polish（Phase 6）**：依赖三条故事完成。

### Within Each Story

1. 测试先写并确认失败；
2. Service → Controller；
3. API 类型 → 页面；
4. 页面测试先于页面实现。

### Parallel Opportunities

- T002 / T003 可并行；
- T004 / T005 / T006 三组测试可并行；
- T007 / T008 可并行（不同文件）；
- T012 / T013 / T014 / T015 可并行（四个前端测试文件）；
- T018 与 T019 的样式准备可并行；
- T021 / T022 / T023 可并行；
- T036 / T037 可并行。

---

## Implementation Strategy

### MVP First

1. Phase 1 + Phase 2；
2. US76（提交）→ 独立验证：C 端能提交、后台能看到待审核；
3. US77（通过）→ 独立验证：通过后企业中心可用；
4. US78（驳回/重提）→ 补齐运营闭环；
5. Polish + quickstart。

### 明确不做（本任务清单外）

- 生产 SQL 执行、后端 / 管理端 / 门面站发布（宪法原则 VI，需所有者当次确认）；
- 文件上传、工商核验、通知、试用授权、认领已有企业。
