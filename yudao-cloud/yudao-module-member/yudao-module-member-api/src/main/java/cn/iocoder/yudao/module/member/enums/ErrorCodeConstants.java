package cn.iocoder.yudao.module.member.enums;

import cn.iocoder.yudao.framework.common.exception.ErrorCode;

/**
 * Member 错误码枚举类
 * <p>
 * member 系统，使用 1-004-000-000 段
 */
public interface ErrorCodeConstants {

    // ========== 用户相关  1-004-001-000 ============
    ErrorCode USER_NOT_EXISTS = new ErrorCode(1_004_001_000, "用户不存在");
    ErrorCode USER_MOBILE_NOT_EXISTS = new ErrorCode(1_004_001_001, "手机号未注册用户");
    ErrorCode USER_MOBILE_USED = new ErrorCode(1_004_001_002, "修改手机失败，该手机号({})已经被使用");
    ErrorCode USER_POINT_NOT_ENOUGH = new ErrorCode(1_004_001_003, "用户积分余额不足");
    ErrorCode USER_EMAIL_USED = new ErrorCode(1_004_001_004, "修改邮箱失败，该邮箱({})已经被使用");
    ErrorCode USER_MOBILE_REGISTERED = new ErrorCode(1_004_001_005, "该手机号({})已经注册会员");

    // ========== AUTH 模块 1-004-003-000 ==========
    ErrorCode AUTH_LOGIN_BAD_CREDENTIALS = new ErrorCode(1_004_003_000, "登录失败，账号密码不正确");
    ErrorCode AUTH_LOGIN_USER_DISABLED = new ErrorCode(1_004_003_001, "登录失败，账号被禁用");
    ErrorCode AUTH_SOCIAL_USER_NOT_FOUND = new ErrorCode(1_004_003_005, "登录失败，解析不到三方登录信息");
    ErrorCode AUTH_MOBILE_USED = new ErrorCode(1_004_003_007, "手机号已经被使用");
    ErrorCode AUTH_SMS_CAPTCHA_ERROR = new ErrorCode(1_004_003_008, "图形验证码校验未通过，请重新验证");
    ErrorCode AUTH_DESKTOP_SESSION_KICKED = new ErrorCode(1_004_003_009, "账号已在其他设备登录");

    // ========== 用户收件地址 1-004-004-000 ==========
    ErrorCode ADDRESS_NOT_EXISTS = new ErrorCode(1_004_004_000, "用户收件地址不存在");

    //========== 用户标签 1-004-006-000 ==========
    ErrorCode TAG_NOT_EXISTS = new ErrorCode(1_004_006_000, "用户标签不存在");
    ErrorCode TAG_NAME_EXISTS = new ErrorCode(1_004_006_001, "用户标签已经存在");
    ErrorCode TAG_HAS_USER = new ErrorCode(1_004_006_002, "用户标签下存在用户，无法删除");

    //========== 积分配置 1-004-007-000 ==========

    //========== 积分记录 1-004-008-000 ==========
    ErrorCode POINT_RECORD_BIZ_NOT_SUPPORT = new ErrorCode(1_004_008_000, "用户积分记录业务类型不支持");

    //========== 签到配置 1-004-009-000 ==========
    ErrorCode SIGN_IN_CONFIG_NOT_EXISTS = new ErrorCode(1_004_009_000, "签到天数规则不存在");
    ErrorCode SIGN_IN_CONFIG_EXISTS = new ErrorCode(1_004_009_001, "签到天数规则已存在");

    //========== 签到配置 1-004-010-000 ==========
    ErrorCode SIGN_IN_RECORD_TODAY_EXISTS = new ErrorCode(1_004_010_000, "今日已签到，请勿重复签到");

    //========== 用户等级 1-004-011-000 ==========
    ErrorCode LEVEL_NOT_EXISTS = new ErrorCode(1_004_011_000, "用户等级不存在");
    ErrorCode LEVEL_NAME_EXISTS = new ErrorCode(1_004_011_001, "用户等级名称[{}]已被使用");
    ErrorCode LEVEL_VALUE_EXISTS = new ErrorCode(1_004_011_002, "用户等级值[{}]已被[{}]使用");
    ErrorCode LEVEL_EXPERIENCE_MIN = new ErrorCode(1_004_011_003, "升级经验必须大于上一个等级[{}]设置的升级经验[{}]");
    ErrorCode LEVEL_EXPERIENCE_MAX = new ErrorCode(1_004_011_004, "升级经验必须小于下一个等级[{}]设置的升级经验[{}]");
    ErrorCode LEVEL_HAS_USER = new ErrorCode(1_004_011_005, "用户等级下存在用户，无法删除");

    ErrorCode EXPERIENCE_BIZ_NOT_SUPPORT = new ErrorCode(1_004_011_201, "用户经验业务类型不支持");

    //========== 用户分组 1-004-012-000 ==========
    ErrorCode GROUP_NOT_EXISTS = new ErrorCode(1_004_012_000, "用户分组不存在");
    ErrorCode GROUP_HAS_USER = new ErrorCode(1_004_012_001, "用户分组下存在用户，无法删除");

    //========== 微信扫码登录 1-004-013-000 ==========
    ErrorCode WECHAT_LOGIN_TICKET_NOT_EXISTS = new ErrorCode(1_004_013_000, "本次登录已过期，请重新扫码");
    ErrorCode WECHAT_LOGIN_TICKET_STATUS_INVALID = new ErrorCode(1_004_013_001, "登录状态不正确，请重新扫码");

    //========== MaxLabel 会员体系 1-004-014-000 ==========
    ErrorCode MEMBER_SUBSCRIPTION_REQUIRED = new ErrorCode(1_004_014_000, "会员订阅未生效或已过期");
    ErrorCode MEMBER_TEMPLATE_NOT_FOUND = new ErrorCode(1_004_014_001, "模板不存在或无权限");
    ErrorCode MEMBER_TEMPLATE_TOO_LARGE = new ErrorCode(1_004_014_002, "模板超过 16 MB 限制");
    ErrorCode MEMBER_TEMPLATE_QUOTA_EXCEEDED = new ErrorCode(1_004_014_003, "云端模板数量或容量超过上限");
    ErrorCode MEMBER_TEMPLATE_INVALID = new ErrorCode(1_004_014_004, "模板内容或字段不合法");
    ErrorCode MEMBER_SHARED_TEMPLATE_NOT_FOUND = new ErrorCode(1_004_014_005, "共享模板不存在或未通过审核");
    ErrorCode MEMBER_SHARED_TEMPLATE_INVALID_STATUS = new ErrorCode(1_004_014_006, "共享模板当前状态不允许该操作");
    ErrorCode MEMBER_PRINT_RECORD_INVALID = new ErrorCode(1_004_014_007, "打印记录字段不合法");
    ErrorCode MEMBER_SUBSCRIPTION_PERIOD_INVALID = new ErrorCode(1_004_014_008, "会员订阅周期不合法");

    //========== MaxLabel 企业会员 1-004-015-000 ==========
    ErrorCode MEMBER_ORG_NOT_EXISTS = new ErrorCode(1_004_015_000, "企业不存在");
    ErrorCode MEMBER_ORG_DISABLED = new ErrorCode(1_004_015_001, "企业已停用");
    ErrorCode MEMBER_ORG_NOT_ADMIN = new ErrorCode(1_004_015_002, "仅企业管理员可执行该操作");
    ErrorCode MEMBER_ORG_MOBILE_NOT_REGISTERED = new ErrorCode(1_004_015_003, "该手机号尚未注册，请对方先注册");
    ErrorCode MEMBER_ORG_MEMBER_IN_OTHER = new ErrorCode(1_004_015_004, "该会员已属于其他企业，请先退出原企业");
    ErrorCode MEMBER_ORG_MEMBER_ALREADY = new ErrorCode(1_004_015_005, "该会员已在本企业");
    ErrorCode MEMBER_ORG_NOT_MEMBER = new ErrorCode(1_004_015_006, "该会员不是本企业成员");
    ErrorCode MEMBER_ORG_OWNER_REQUIRED = new ErrorCode(1_004_015_007, "企业必须保留一个 OWNER");
    ErrorCode MEMBER_ORG_OWNER_CANNOT_LEAVE = new ErrorCode(1_004_015_008, "OWNER 不能直接退出，请先转交");
    ErrorCode MEMBER_ORG_SEAT_FULL = new ErrorCode(1_004_015_009, "企业席位已用完");
    ErrorCode MEMBER_ORG_SEAT_ALREADY = new ErrorCode(1_004_015_010, "该会员已有有效席位");
    ErrorCode MEMBER_ORG_SEAT_NOT_EXISTS = new ErrorCode(1_004_015_011, "该会员没有有效席位");
    ErrorCode MEMBER_ORG_RENEWAL_SEATS_TOO_FEW = new ErrorCode(1_004_015_012, "续费席位数不能少于当前席位数（当前 {} 个）");
    ErrorCode MEMBER_ORG_DISSOLVE_HAS_MEMBERS = new ErrorCode(1_004_015_013, "企业还有其他成员，请先移出后再解散");
    ErrorCode MEMBER_ORG_DISSOLVE_OWNER_ONLY = new ErrorCode(1_004_015_014, "企业成员数据异常：仅剩 OWNER 时才能解散");

    //========== MaxLabel 企业认证 1-004-020-000 ==========
    ErrorCode MEMBER_ORG_CERT_NAME_REQUIRED = new ErrorCode(1_004_020_000, "请填写企业名称");
    ErrorCode MEMBER_ORG_CERT_CREDIT_CODE_INVALID = new ErrorCode(1_004_020_001, "统一社会信用代码应为 18 位数字或大写字母");
    ErrorCode MEMBER_ORG_CERT_CONTACT_REQUIRED = new ErrorCode(1_004_020_002, "请填写联系人姓名");
    ErrorCode MEMBER_ORG_CERT_MOBILE_INVALID = new ErrorCode(1_004_020_003, "请填写正确的联系人手机号");
    ErrorCode MEMBER_ORG_CERT_PENDING_EXISTS = new ErrorCode(1_004_020_004, "已有待审核的认证申请，请耐心等待");
    ErrorCode MEMBER_ORG_CERT_ALREADY_IN_ORG = new ErrorCode(1_004_020_005, "你已是企业用户，无需重复认证");
    ErrorCode MEMBER_ORG_CERT_STATUS_NOT_PENDING = new ErrorCode(1_004_020_006, "该申请已审核，不能重复审核");
    ErrorCode MEMBER_ORG_CERT_ORG_EXISTS = new ErrorCode(1_004_020_007, "已存在同名或同统一社会信用代码的企业，请人工处理");
    ErrorCode MEMBER_ORG_CERT_APPLICANT_IN_ORG = new ErrorCode(1_004_020_008, "申请人已加入其他企业，不能通过认证");
    ErrorCode MEMBER_ORG_CERT_APPLICANT_NOT_FOUND = new ErrorCode(1_004_020_009, "申请人不存在，不能通过认证");
    ErrorCode MEMBER_ORG_CERT_REJECT_REASON_REQUIRED = new ErrorCode(1_004_020_010, "请填写驳回原因");
    ErrorCode MEMBER_ORG_CERT_NOT_FOUND = new ErrorCode(1_004_020_011, "认证申请不存在");
    ErrorCode MEMBER_ORG_CERT_CONTACT_TOO_LONG = new ErrorCode(1_004_020_012, "联系人姓名不能超过 64 个字符");

    //========== MaxLabel 共享内容空间 1-004-016-000 ==========
    ErrorCode MEMBER_SHARE_SCOPE_INVALID = new ErrorCode(1_004_016_000, "空间类型不合法");
    ErrorCode MEMBER_SHARE_CONTENT_NOT_FOUND = new ErrorCode(1_004_016_001, "内容不存在或无权限");
    ErrorCode MEMBER_SHARE_CONTENT_TYPE_INVALID = new ErrorCode(1_004_016_002, "不支持的内容类型或扩展名");
    ErrorCode MEMBER_SHARE_CONTENT_TOO_LARGE = new ErrorCode(1_004_016_003, "文件超过 16 MB 限制");
    ErrorCode MEMBER_SHARE_CONTENT_INVALID = new ErrorCode(1_004_016_004, "内容或字段不合法");
    ErrorCode MEMBER_SHARE_QUOTA_EXCEEDED = new ErrorCode(1_004_016_005, "空间容量不足（已用 {}，上限 {}）");
    ErrorCode MEMBER_SHARE_FOLDER_NOT_FOUND = new ErrorCode(1_004_016_006, "文件夹不存在或无权限");
    ErrorCode MEMBER_SHARE_FOLDER_NOT_EMPTY = new ErrorCode(1_004_016_007, "文件夹内还有内容，请先清空或移动");
    ErrorCode MEMBER_SHARE_FOLDER_NO_ROOT = new ErrorCode(1_004_016_008, "企业空间必须先选择文件夹");
    ErrorCode MEMBER_SHARE_SEAT_REQUIRED = new ErrorCode(1_004_016_009, "需要企业席位才能使用企业空间");
    ErrorCode MEMBER_SHARE_ENTERPRISE_READ_ONLY = new ErrorCode(1_004_016_010, "企业授权已到期或企业已停用，仅可浏览、下载与删除");
    ErrorCode MEMBER_SHARE_FOLDER_MEMBER_INVALID = new ErrorCode(1_004_016_011, "可见成员不属于本企业");
    ErrorCode MEMBER_PLATFORM_CONTENT_NOT_FOUND = new ErrorCode(1_004_016_012, "平台内容不存在或已下架");
    ErrorCode MEMBER_SHARED_TEMPLATE_SUBMIT_CLOSED = new ErrorCode(1_004_016_013, "会员投稿已关闭，请由平台运营维护");
    ErrorCode MEMBER_SHARE_FILE_STORAGE_FAILED = new ErrorCode(1_004_016_014, "文件保存失败，请稍后重试");
    ErrorCode MEMBER_PLATFORM_CONTENT_CATEGORY_EXISTS = new ErrorCode(1_004_016_015, "分类名称已存在");
    ErrorCode MEMBER_PLATFORM_CONTENT_CATEGORY_NOT_FOUND = new ErrorCode(1_004_016_016, "分类不存在");
    ErrorCode MEMBER_SHARE_FOLDER_NAME_EXISTS = new ErrorCode(1_004_016_017, "同一目录下已存在同名文件夹");
    ErrorCode MEMBER_SHARE_FOLDER_MOVE_INVALID = new ErrorCode(1_004_016_018, "不能把文件夹移动到自身或其子文件夹下");

    //========== MaxLabel LabelShop 模板导入 1-004-018-000 ==========
    ErrorCode MEMBER_LABELSHOP_CREDENTIAL_REQUIRED = new ErrorCode(1_004_018_001,
            "请填写历史系统账号、密码并确认授权");
    ErrorCode MEMBER_LABELSHOP_LOGIN_FAILED = new ErrorCode(1_004_018_002, "历史系统登录失败，请检查账号密码");
    ErrorCode MEMBER_LABELSHOP_UPSTREAM_ERROR = new ErrorCode(1_004_018_003, "历史系统接口异常，请稍后重试");
    ErrorCode MEMBER_LABELSHOP_IMPORT_RUNNING = new ErrorCode(1_004_018_004, "该企业已有导入任务在进行");
    ErrorCode MEMBER_LABELSHOP_TASK_NOT_FOUND = new ErrorCode(1_004_018_005, "导入任务不存在");
    ErrorCode MEMBER_LABELSHOP_OWNER_MISSING = new ErrorCode(1_004_018_006, "企业缺少有效 OWNER，无法导入");
    ErrorCode MEMBER_LABELSHOP_ORG_READ_ONLY = new ErrorCode(1_004_018_007,
            "企业授权已到期或企业已停用，不能导入");
    ErrorCode MEMBER_LABELSHOP_TASK_REJECTED = new ErrorCode(1_004_018_008, "导入任务繁忙，请稍后重试");
    ErrorCode MEMBER_LABELSHOP_SUBJECT_REQUIRED = new ErrorCode(1_004_018_009, "请指定企业或会员");

    //========== MaxLabel 授权看板 / 赠送 1-004-019-000 ==========
    ErrorCode LICENSE_TARGET_NOT_FOUND = new ErrorCode(1_004_019_001, "赠送对象不存在");
    ErrorCode LICENSE_ORG_DISABLED = new ErrorCode(1_004_019_002, "企业已停用，请先启用后再赠送");
    ErrorCode LICENSE_GIFT_MONTHS_INVALID = new ErrorCode(1_004_019_003, "赠送时长只能选择 1 / 3 / 6 / 12 个月");
    /** 占位符是"最多还能送几个月" */
    ErrorCode LICENSE_GIFT_LIMIT_EXCEEDED = new ErrorCode(1_004_019_004, "赠送后剩余时长不能超过 12 个月，当前最多还能赠送 {} 个月");
    ErrorCode LICENSE_GIFT_SEATS_INVALID = new ErrorCode(1_004_019_005, "赠送席位数必须大于 0");
    ErrorCode LICENSE_GIFT_MONTHS_REQUIRED = new ErrorCode(1_004_019_006, "该企业当前没有有效授权，赠送席位时必须同时填写时长");
    ErrorCode LICENSE_GIFT_REASON_REQUIRED = new ErrorCode(1_004_019_007, "请填写赠送理由");
    ErrorCode LICENSE_GIFT_CONTENT_INVALID = new ErrorCode(1_004_019_008, "个人会员只能赠送时长；企业可赠送席位或时长");
    ErrorCode LICENSE_GRANT_NOT_FOUND = new ErrorCode(1_004_019_009, "赠送记录不存在");
    ErrorCode LICENSE_GRANT_ALREADY_REVOKED = new ErrorCode(1_004_019_010, "这笔赠送已经撤回过了");
    ErrorCode LICENSE_GRANT_NOT_LATEST = new ErrorCode(1_004_019_011, "只能撤回该客户最近一笔赠送（之后已有新的权益变动）");
    /** 占位符是"已分配的席位数" */
    ErrorCode LICENSE_GRANT_SEATS_IN_USE = new ErrorCode(1_004_019_012, "该企业还有 {} 个席位已分配，请先在企业管理里撤销席位分配再撤回");
    ErrorCode LICENSE_GRANT_REVOKE_CONFLICT = new ErrorCode(1_004_019_013, "这笔赠送之后的权益已发生变化，无法撤回");
    ErrorCode LICENSE_GRANT_REVOKE_REASON_REQUIRED = new ErrorCode(1_004_019_014, "请填写撤回理由");

    //========== MaxLabel 加密狗 1-004-021-000 ==========
    ErrorCode MEMBER_DONGLE_LOCK_NO_INVALID = new ErrorCode(1_004_021_000, "锁号格式不正确（仅支持字母/数字，1~64 位）");
    ErrorCode MEMBER_DONGLE_LOCK_NO_EXISTS = new ErrorCode(1_004_021_001, "锁号已存在");
    ErrorCode MEMBER_DONGLE_NOT_EXISTS = new ErrorCode(1_004_021_002, "加密狗不存在");
    ErrorCode MEMBER_DONGLE_STATUS_INVALID = new ErrorCode(1_004_021_003, "加密狗状态不合法");
    ErrorCode MEMBER_DONGLE_DISABLED = new ErrorCode(1_004_021_004, "加密狗已停用或挂失，不能执行该操作");
    ErrorCode MEMBER_DONGLE_NOT_BOUND = new ErrorCode(1_004_021_005, "加密狗未绑定客户");
    ErrorCode MEMBER_DONGLE_NOT_OWNER = new ErrorCode(1_004_021_006, "加密狗不属于当前客户");
    ErrorCode MEMBER_DONGLE_TIME_RANGE_INVALID = new ErrorCode(1_004_021_007, "结束时间必须晚于开始时间");
    ErrorCode MEMBER_DONGLE_REASON_REQUIRED = new ErrorCode(1_004_021_008, "请填写原因");
    ErrorCode MEMBER_DONGLE_PERIOD_INVALID = new ErrorCode(1_004_021_009, "授权周期不合法");
    ErrorCode MEMBER_DONGLE_GRANT_MODE_INVALID = new ErrorCode(1_004_021_010, "授权方式不合法");
    ErrorCode MEMBER_DONGLE_REFUND_NOT_LATEST = new ErrorCode(1_004_021_011, "仅支持回滚该锁最近一笔未退款授权");
    ErrorCode MEMBER_DONGLE_REFUND_ALREADY = new ErrorCode(1_004_021_012, "该笔授权已退款");
    ErrorCode MEMBER_DONGLE_ALERT_NOT_FOUND = new ErrorCode(1_004_021_013, "告警不存在");
    ErrorCode MEMBER_DONGLE_ALERT_ALREADY_HANDLED = new ErrorCode(1_004_021_014, "告警已处理，不能重复操作");
    ErrorCode MEMBER_DONGLE_ORDER_SINGLE_ONLY = new ErrorCode(1_004_021_015, "加密狗授权订单需单独下单且数量为 1");
    ErrorCode MEMBER_DONGLE_ORDER_LOCK_REQUIRED = new ErrorCode(1_004_021_016, "请选择要续费的加密狗");

}
