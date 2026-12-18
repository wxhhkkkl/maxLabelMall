# Quickstart：026 精锐5 加密狗离线授权

本指南用于开发联调与上线前人工验收。自动化测试覆盖到期计算、幂等发放、退款回滚、告警规则、
C 端/管理端页面与桌面端适配器；**真实 Virbox 联调与真实加密狗插拔为人工验收项**。

## 0. 外部依赖与前置（必须先落实）

| 项 | 需要什么 | 状态 |
|---|---|---|
| D1 | Virbox OpenAPI 手册 + 开发者凭据 + 产品/许可模板标识 | ✅ 手册与 `Virbox_AppID`/`Virbox_Secret`、`licenseId=20261208` 已核对；OpenAPI 不需要模板；待确认许可参数/计费/测试写权限（见 `contracts/virbox-openapi.md` §5） |
| D2 | Virbox 开发者专属 SDK：`D:\virboxsdk\senseshield\sdk`（x64 `slm_runtime.dll` 等 + 头文件）；`Virbox_API_Secret` = Runtime API 密码 | ✅ 已提供并确认 |
| D3 | Virbox 运营配置：后端登记/授权时自动 `dm/autoUpgradeSwitcher(true)`；测试锁 `A7F900000001` 为 `FOREVER` 永久锁（停用/挂失 = `LOCK + 删除许可`，恢复 = `UNLOCK + 重新下发`，已确认）；锁号格式暂按字母/数字 1~64 位宽松校验 | ✅ 确认；联调可用 `A7F900000001` 写入 |
| D4 | 管理端配置加密狗授权商品（SPU/SKU）+ 计划（scope=加密狗，周期/售价）；售价 ¥1280、SKU 未配置、周期待确认（暂按 12 个月） | ☐ 上线前配置 |
| D5 | 真实精锐5 锁（已写许可 / 空白）+ 安装 Virbox 用户工具的测试电脑 | ☐ 人工验收 |

> Virbox 用户工具下载：https://lm.virbox.com/tools.html
> 客户联网刷新事实依据：安装 Virbox 用户工具后，插拔锁 / 每 12 小时自动检测 / 右键
> 「刷新本地加密锁」可拉取云签许可；「在线自动升级」默认关闭，需在开发者中心开启。

## 1. 数据库迁移（满足依赖后再执行；发版须所有者确认）

```bash
# 幂等脚本：4 张新表 + trade_order.maxlabel_dongle_id + 菜单/权限点
python scripts/apply_003_filter_dimension.py --file yudao-cloud/sql/mysql/056-dongle-offline-license.sql
```

回查（示例）：

```sql
SELECT table_name FROM information_schema.tables
 WHERE table_schema = DATABASE()
   AND table_name IN ('maxlabel_dongle','maxlabel_dongle_license',
                      'maxlabel_dongle_bind_log','maxlabel_dongle_alert');
SELECT column_name FROM information_schema.columns
 WHERE table_schema = DATABASE() AND table_name = 'trade_order'
   AND column_name = 'maxlabel_dongle_id';
SELECT permission FROM system_menu WHERE permission LIKE 'member:dongle:%' ORDER BY permission;
```

## 2. 配置

`application.yaml` 已有非敏感默认项（`yudao.maxlabel.dongle.*` 与 `yudao.maxlabel.virbox.*`：
`base-url=https://openapi.senseyun.com`、`license-id=20261208`、`concurrent=1`、
`concurrent-type=winUserSession`、`modules=[1]`、`auto-upgrade-on-register=true`）。
**凭据只放 `application-my.yaml`（已 gitignore）或环境变量**：

```yaml
yudao:
  maxlabel:
    virbox:
      app-id: <Virbox_AppID>       # .env 的 Virbox_AppID
      secret: <Virbox_Secret>      # .env 的 Virbox_Secret（OpenAPI Secret，不是 API 密码）
      # enabled 默认 true；本地无凭据可设 false 走 Mock（仅测试，不用于生产）
```

桌面端读锁（`../maxlabel/app`）：

```text
MAXLABEL_VIRBOX_DLL_DIR=D:/virboxsdk/senseshield/sdk/API/C/dll/x64   # 默认值；打包时复制到 resources/virbox
MAXLABEL_VIRBOX_API_PASSWORD=<Virbox_API_Secret>                     # .env；不要提交 git
MAXLABEL_VIRBOX_LICENSE_ID=20261208
```

发布构建：`npm run build:win` 会先执行 `scripts/prepare-virbox.cjs`（从上述环境变量或同级
`maxLabelMall/.env` 读取 `Virbox_API_Secret`，复制 `slm_runtime.dll`/`ssc_service.dll`/
`libeay32.dll`/`libx509.dll` 到 `app/native/virbox/` 并生成 `config.json`，该目录已 gitignore；
electron-builder 通过 `extraResources` 打进 `resources/virbox/`）。**不复制 `slm_runtime_dev.dll`**。

## 3. 自动化验证

```bash
# 后端（注意：带 -am，避免读取本地仓库旧 jar；必要时先清理 IDE 脏 class）
cd yudao-cloud
mvn -pl yudao-module-member/yudao-module-member-server -am test
mvn -pl yudao-module-mall/yudao-module-trade-server -am test
mvn -pl yudao-module-mall/yudao-module-product-server -am test

# 管理端
cd yudao-cloud/yudao-ui/yudao-ui-admin-vue3
pnpm test -- --run src/views/member/dongle

# 门面站
cd storefront
pnpm test -- --run src/views/MyDongleView.spec.ts src/router

# 桌面端（跨仓库 ../maxlabel）
cd ../maxlabel/app
npm run typecheck && npm run test:unit
```

重点断言：

- 到期计算：未过期续费、已过期续费、多次续费、跨月/闰年、管理端设置起止误差 0 天；
- 订单幂等：重复回调只续期一次；同锁并发续费串行不丢更新；
- 退款：用户端不可退；后台仅最近一笔全额退款可回滚；部分退款不动；
- 可见性：加密狗商品不出现在公开商城首页/列表/搜索；
- 告警：8 类场景生成、合并、处理、自动收敛正确；
- 桌面端：fake vendor 结果映射正确，失败一律无效；上报失败不影响离线解锁。

## 4. 人工验收清单（需 D1~D5）

### 4.1 管理端登记与首期授权
1. 管理端「软件管理 → 加密狗管理」→ 登记测试锁号（12 位外壳编号）、绑定测试会员、
   选择首次授权 12 个月与原因 → 保存；
2. 断言：列表出现该锁、状态正常、到期日正确、同步状态「已同步」；详情显示流水、
   绑定日志；重复登记同锁号被拒绝；输入带空格/小写锁号被规范化；
3. 关闭/模拟 Virbox 失败后再登记另一把锁：断言商城到期时间仍生效、同步状态「失败」、
   告警出现 `SYNC_FAILED`；恢复 mock/网络后点「重试同步」成功，告警按规则收敛。

### 4.2 桌面端离线使用（真实锁）
1. 按 D3 写锁/下发首期许可（或在联网电脑安装 Virbox 用户工具、插锁一次刷新），确认
   `ssclt -l local` 或用户工具可见有效许可；
2. 测试电脑**断网**启动 MaxLabel 发布版（含专用 SDK DLL），插入有效的精锐5 锁：
   - 起始页显示「加密狗（全部功能）」，未登录商城也可新建/编辑/保存/打印；
   - 拔出锁：≤2 秒进入只读并提示，未保存内容保留；重插无需重启恢复；
3. 插入空白/过期/损坏锁：不放行，提示对应原因；卸载/停止 Virbox 用户工具服务：
   不放行并提示检查工具；确认**没有**回退到卷标/序列号匹配；
4. 开发构建验证测试注入仍可用，但打包构建不接受（防止绕过）。

### 4.3 门面站续费与刷新
1. 用绑定该锁的会员登录门面站 → 个人中心「我的加密狗」：显示锁号、状态、到期日、
   剩余天数、刷新指引；看不到他人锁；
2. 点「续费」选择服务端返回的周期（如 12 个月）→ 结算页金额/周期与服务端一致，
   订单只含该加密狗 SKU、数量 1、不能加其他商品；
3. 支付成功：订单直接「已完成」且无待发货；「我的加密狗」到期日顺延；管理端出现续费
   流水与同步记录；页面显示刷新指引（含 https://lm.virbox.com/tools.html）；
4. 把锁插到联网电脑（Virbox 用户工具运行，按 D3 已开启自动升级），插拔锁或右键刷新；
   等待刷新后，把锁插回离线电脑：应可用到新到期日；
5. 重复支付回调测试（模拟）：到期日只加一次；未支付取消订单不影响到期日；
6. 过期锁续费：新到期日 = 当前时间 + 周期。

### 4.4 管理端管理所有锁
1. 列表按锁号/手机号/状态/到期区间/同步状态筛选，顶部汇总数字与列表一致；
2. 详情直接续费 6 个月（填原因）→ 流水与到期变化、审计操作人；
3. 直接设置起止时间 → 生效；结束≤开始被拒；
4. 停用/挂失 → 状态变化、Virbox 收回已调用、C 端显示停用且不能续费；
   恢复 → 重新下发当前有效期；
5. 换绑到另一会员 → 原会员看不到、新会员可见；30 天内第 3 次换绑触发频繁换绑告警。

### 4.5 校验与异常告警
1. 桌面端联网上报正常有效锁 → 管理端最近上报/刷新时间更新，不产生异常告警；
2. 构造/模拟上报：未登记锁号 → `UNKNOWN_DONGLE`；已停用锁上报有效 → `DISABLED_DONGLE_USED`
   且响应 `deny=true`，桌面端在线按无效处理；
3. 续费后超过刷新超时仍上报旧到期日 → `REFRESH_OVERDUE`；刷新后上报新到期日 → 最近刷新时间
   更新，告警按规则收敛；
4. 桌面端以会员 A 登录却插着绑定给会员 B 的锁 → `MULTI_ACCOUNT`；
5. 同一告警再次触发 → 合并为同一条（次数+1、最近时间更新）；管理员处理/忽略后下次触发
   新建一条待处理，历史保留；
6. 到期前 30 天：管理端出现到期提醒，C 端显示续费提醒；**无**短信/微信/邮件发送。

### 4.6 管理端代客与退款
1. 锁详情「直接续费」不生成订单不提现支付；写流水与审计；
2. 017 代客下单选择加密狗 SKU + 该客户绑定锁 → 创建订单、后台确认/扫码支付 → 自动续期；
   未指定锁/非该客户锁/停用锁被拒；
3. 管理端对加密狗订单做全额退款：
   - 是最近一笔且全额 → 到期时间回滚、流水 refunded=1 + 回滚流水 + 重新下发 Virbox；
   - 非最近一笔或部分退款 → 被拒绝且授权不变；
4. 用户端订单详情无申请退款入口，直接调用售后接口被拒。

## 5. 显式不验证项（本期范围外 / 不自动化）

- **不自动验证**：真实 Virbox 云端签发到锁的时效、Virbox 平台计费与配额、锁硬件生产/物流、
  丢锁补发、Linux/macOS 桌面读锁、D2C 离线升级包路径（见 spec 非目标）。
- **不自动化**：真实加密狗插拔/过期/损坏的物理场景 → 4.2/4.5 人工清单验收。
- **不验证**：短信/邮件/微信通知（Q185 明确不做）。

## 6. 上线顺序与回滚

**上线顺序**（需所有者明确确认后执行，宪法 VI）：
1. 落实 D1~D4，写生产配置（Virbox `enabled=true` 且凭据齐全；配置完整校验）；
2. 执行 `sql/mysql/056-dongle-offline-license.sql`；
3. 发布后端 → 在 XXL-Job 管理端注册 `maxLabelDongleScanJob`（建议每日）与
   `maxLabelDongleRetrySyncJob`（建议每小时）并开启；冒烟接口；
4. 发布管理端（管理员重新登录刷新菜单/权限）；
5. 发布门面站；
6. 发布桌面端新版本（含厂商读锁与上报）——先于通知客户使用加密狗；
7. 运营在管理端登记真实锁号、绑定客户、下发首期授权并指导联网插锁一次；
8. 观察管理端告警看板与上报记录。

**回滚**：
1. 桌面端/门面站/管理端/后端按新→旧回退；
2. 删除/停用 `member:dongle:%` 菜单与角色授权关闭入口（接口变 403）；
3. 数据库回滚（先导出锁档案、流水、绑定日志、告警留档）：
   ```sql
   DROP TABLE IF EXISTS maxlabel_dongle_alert;
   DROP TABLE IF EXISTS maxlabel_dongle_bind_log;
   DROP TABLE IF EXISTS maxlabel_dongle_license;
   DROP TABLE IF EXISTS maxlabel_dongle;
   ALTER TABLE trade_order DROP COLUMN maxlabel_dongle_id;
   ```
4. Virbox 平台已签发/更新的锁许可不会随系统回滚自动消失：需在 Virbox 开发者中心人工
   删除/恢复对应锁的许可；
5. 既有会员、订单、支付、发票数据不受影响；已支付的加密狗订单按旧规则留存，客服人工处理。
