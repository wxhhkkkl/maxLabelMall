package cn.iocoder.yudao.module.member.controller.admin.dongle;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.member.controller.admin.dongle.vo.*;
import cn.iocoder.yudao.module.member.dal.dataobject.dongle.MaxLabelDongleAlertDO;
import cn.iocoder.yudao.module.member.dal.dataobject.dongle.MaxLabelDongleBindLogDO;
import cn.iocoder.yudao.module.member.dal.dataobject.dongle.MaxLabelDongleDO;
import cn.iocoder.yudao.module.member.dal.dataobject.dongle.MaxLabelDongleLicenseDO;
import cn.iocoder.yudao.module.member.dal.dataobject.user.MemberUserDO;
import cn.iocoder.yudao.module.member.dal.mysql.user.MemberUserMapper;
import cn.iocoder.yudao.module.member.enums.dongle.MaxLabelDongleAlertStatusEnum;
import cn.iocoder.yudao.module.member.enums.dongle.MaxLabelDongleAlertTypeEnum;
import cn.iocoder.yudao.module.member.enums.dongle.MaxLabelDongleBindActionEnum;
import cn.iocoder.yudao.module.member.enums.dongle.MaxLabelDongleLicenseActionEnum;
import cn.iocoder.yudao.module.member.enums.dongle.MaxLabelDongleStatusEnum;
import cn.iocoder.yudao.module.member.service.dongle.DongleValidityCalculator;
import cn.iocoder.yudao.module.member.service.dongle.MaxLabelDongleAlertService;
import cn.iocoder.yudao.module.member.service.dongle.MaxLabelDongleProperties;
import cn.iocoder.yudao.module.member.service.dongle.MaxLabelDongleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertMap;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertSet;
import static cn.iocoder.yudao.module.member.enums.ErrorCodeConstants.MEMBER_DONGLE_NOT_EXISTS;

@Tag(name = "管理后台 - MaxLabel 加密狗")
@RestController
@RequestMapping("/member/dongle")
@Validated
public class MaxLabelDongleController {

    @Resource
    private MaxLabelDongleService dongleService;
    @Resource
    private MaxLabelDongleAlertService alertService;
    @Resource
    private MaxLabelDongleProperties properties;
    @Resource
    private MemberUserMapper memberUserMapper;

    @GetMapping("/page")
    @Operation(summary = "加密狗分页")
    @PreAuthorize("@ss.hasPermission('member:dongle:query')")
    public CommonResult<PageResult<AdminDongleRespVO>> getPage(@Valid AdminDonglePageReqVO reqVO) {
        PageResult<MaxLabelDongleDO> page = dongleService.getPage(reqVO);
        Map<Long, MemberUserDO> memberMap = getMemberMap(page.getList());
        List<AdminDongleRespVO> list = page.getList().stream()
                .map(dongle -> toRespVO(dongle, memberMap.get(dongle.getOwnerMemberId())))
                .collect(Collectors.toList());
        return success(new PageResult<>(list, page.getTotal()));
    }

    @GetMapping("/summary")
    @Operation(summary = "加密狗汇总统计")
    @PreAuthorize("@ss.hasPermission('member:dongle:query')")
    public CommonResult<AdminDongleSummaryRespVO> getSummary() {
        return success(dongleService.getSummary());
    }

    @GetMapping("/get")
    @Operation(summary = "加密狗详情")
    @Parameter(name = "id", description = "编号", required = true)
    @PreAuthorize("@ss.hasPermission('member:dongle:query')")
    public CommonResult<AdminDongleDetailRespVO> get(@RequestParam("id") Long id) {
        MaxLabelDongleDO dongle = dongleService.getDongle(id);
        if (dongle == null) {
            throw exception(MEMBER_DONGLE_NOT_EXISTS);
        }
        MemberUserDO owner = dongle.getOwnerMemberId() == null ? null
                : memberUserMapper.selectById(dongle.getOwnerMemberId());
        AdminDongleRespVO base = toRespVO(dongle, owner);
        AdminDongleDetailRespVO resp = BeanUtils.toBean(base, AdminDongleDetailRespVO.class);
        resp.setVirboxTemplateId(dongle.getVirboxTemplateId());
        resp.setLastReportMemberId(dongle.getLastReportMemberId());
        resp.setLicenses(dongleService.getLicenses(id).stream().map(this::toLicenseRespVO).collect(Collectors.toList()));
        resp.setBindLogs(dongleService.getBindLogs(id).stream().map(this::toBindLogRespVO).collect(Collectors.toList()));
        resp.setAlerts(alertService.getListByDongleId(id).stream()
                .map(alert -> toAlertRespVO(alert, owner)).collect(Collectors.toList()));
        return success(resp);
    }

    @PostMapping("/create")
    @Operation(summary = "登记加密狗（可同时绑定与首期授权）")
    @PreAuthorize("@ss.hasPermission('member:dongle:create')")
    public CommonResult<AdminDongleOperationRespVO> create(@Valid @RequestBody AdminDongleCreateReqVO reqVO) {
        Long id = dongleService.createDongle(reqVO, SecurityFrameworkUtils.getLoginUserId());
        MaxLabelDongleDO dongle = dongleService.getDongle(id);
        return success(toOperationResp(dongle));
    }

    @PutMapping("/update")
    @Operation(summary = "修改加密狗备注")
    @PreAuthorize("@ss.hasPermission('member:dongle:update')")
    public CommonResult<Boolean> update(@Valid @RequestBody AdminDongleUpdateReqVO reqVO) {
        dongleService.updateRemark(reqVO);
        return success(true);
    }

    @PostMapping("/bind")
    @Operation(summary = "绑定/解绑/换绑会员")
    @PreAuthorize("@ss.hasPermission('member:dongle:update')")
    public CommonResult<Boolean> bind(@Valid @RequestBody AdminDongleBindReqVO reqVO) {
        dongleService.bind(reqVO.getId(), reqVO.getMemberId(), reqVO.getReason(),
                SecurityFrameworkUtils.getLoginUserId());
        return success(true);
    }

    @PostMapping("/unbind")
    @Operation(summary = "解绑会员")
    @PreAuthorize("@ss.hasPermission('member:dongle:update')")
    public CommonResult<Boolean> unbind(@Valid @RequestBody AdminDongleBindReqVO reqVO) {
        dongleService.unbind(reqVO.getId(), reqVO.getReason(), SecurityFrameworkUtils.getLoginUserId());
        return success(true);
    }

    @PostMapping("/update-status")
    @Operation(summary = "停用/挂失/恢复")
    @PreAuthorize("@ss.hasPermission('member:dongle:update')")
    public CommonResult<Boolean> updateStatus(@Valid @RequestBody AdminDongleStatusReqVO reqVO) {
        dongleService.updateStatus(reqVO.getId(), reqVO.getStatus(), reqVO.getReason(),
                SecurityFrameworkUtils.getLoginUserId());
        return success(true);
    }

    @PostMapping("/grant")
    @Operation(summary = "直接续费/设置有效期")
    @PreAuthorize("@ss.hasPermission('member:dongle:grant')")
    public CommonResult<AdminDongleOperationRespVO> grant(@Valid @RequestBody AdminDongleGrantReqVO reqVO) {
        return success(dongleService.grant(reqVO, SecurityFrameworkUtils.getLoginUserId()));
    }

    @PostMapping("/sync")
    @Operation(summary = "重试 Virbox 同步")
    @PreAuthorize("@ss.hasPermission('member:dongle:update')")
    public CommonResult<AdminDongleOperationRespVO> sync(@Valid @RequestBody AdminDongleGrantReqVO reqVO) {
        return success(dongleService.retrySync(reqVO.getId(), SecurityFrameworkUtils.getLoginUserId()));
    }

    @GetMapping("/license/page")
    @Operation(summary = "授权流水分页")
    @PreAuthorize("@ss.hasPermission('member:dongle:query')")
    public CommonResult<PageResult<AdminDongleLicenseRespVO>> getLicensePage(@RequestParam("dongleId") Long dongleId,
                                                                             @Valid PageParam pageParam) {
        PageResult<MaxLabelDongleLicenseDO> page = dongleService.getLicensePage(dongleId, pageParam);
        return success(new PageResult<>(page.getList().stream().map(this::toLicenseRespVO).toList(), page.getTotal()));
    }

    @GetMapping("/simple-list")
    @Operation(summary = "客户名下可用加密狗（代客下单）")
    @PreAuthorize("@ss.hasPermission('member:dongle:query')")
    public CommonResult<List<AdminDongleRespVO>> getSimpleList(@RequestParam("ownerMemberId") Long ownerMemberId) {
        MemberUserDO owner = ownerMemberId == null ? null : memberUserMapper.selectById(ownerMemberId);
        Map<Long, MemberUserDO> memberMap = owner == null ? Map.of() : Map.of(owner.getId(), owner);
        return success(dongleService.getSimpleList(ownerMemberId).stream()
                .map(dongle -> toRespVO(dongle, memberMap.get(dongle.getOwnerMemberId())))
                .toList());
    }

    @GetMapping("/member-simple-list")
    @Operation(summary = "会员选择器")
    @PreAuthorize("@ss.hasPermission('member:dongle:query')")
    public CommonResult<List<AdminDongleMemberSimpleRespVO>> getMemberSimpleList(
            @RequestParam(value = "keyword", required = false) String keyword) {
        LambdaQueryWrapperX<MemberUserDO> query = new LambdaQueryWrapperX<MemberUserDO>()
                .last("LIMIT 20");
        if (StrUtil.isNotBlank(keyword)) {
            query.and(w -> w.like(MemberUserDO::getMobile, keyword)
                    .or().like(MemberUserDO::getNickname, keyword));
        }
        List<AdminDongleMemberSimpleRespVO> list = memberUserMapper.selectList(query).stream()
                .map(user -> new AdminDongleMemberSimpleRespVO(user.getId(), maskMobile(user.getMobile()), user.getNickname()))
                .toList();
        return success(list);
    }

    // ==================== 转换 ====================

    private Map<Long, MemberUserDO> getMemberMap(List<MaxLabelDongleDO> list) {
        Set<Long> memberIds = convertSet(list, MaxLabelDongleDO::getOwnerMemberId, Objects::nonNull);
        if (CollUtil.isEmpty(memberIds)) {
            return Map.of();
        }
        return convertMap(memberUserMapper.selectBatchIds(memberIds), MemberUserDO::getId);
    }

    private AdminDongleRespVO toRespVO(MaxLabelDongleDO dongle, MemberUserDO owner) {
        AdminDongleRespVO vo = BeanUtils.toBean(dongle, AdminDongleRespVO.class);
        LocalDateTime now = LocalDateTime.now();
        vo.setStatusName(MaxLabelDongleStatusEnum.nameOf(dongle.getStatus()));
        vo.setExpireDate(DongleValidityCalculator.displayEndDate(dongle.getExpireTime()));
        vo.setRemainingDays(DongleValidityCalculator.remainingDays(dongle.getExpireTime(), now));
        boolean authorized = dongle.getExpireTime() != null;
        boolean expired = authorized && DongleValidityCalculator.isExpired(dongle.getExpireTime(), now);
        vo.setExpired(expired);
        vo.setExpiringSoon(authorized && !expired
                && !dongle.getExpireTime().isAfter(now.plusDays(properties.getExpireRemindDays())));
        if (owner != null) {
            vo.setOwnerMemberMobile(maskMobile(owner.getMobile()));
            vo.setOwnerMemberNickname(owner.getNickname());
        }
        vo.setPendingAlertCount(alertService.countPendingByLockNo(dongle.getLockNo()));
        return vo;
    }

    private AdminDongleLicenseRespVO toLicenseRespVO(MaxLabelDongleLicenseDO license) {
        AdminDongleLicenseRespVO vo = BeanUtils.toBean(license, AdminDongleLicenseRespVO.class);
        vo.setActionName(MaxLabelDongleLicenseActionEnum.nameOf(license.getAction()));
        return vo;
    }

    private AdminDongleBindLogRespVO toBindLogRespVO(MaxLabelDongleBindLogDO log) {
        AdminDongleBindLogRespVO vo = BeanUtils.toBean(log, AdminDongleBindLogRespVO.class);
        for (MaxLabelDongleBindActionEnum value : MaxLabelDongleBindActionEnum.values()) {
            if (value.getAction().equals(log.getAction())) {
                vo.setActionName(value.getName());
            }
        }
        return vo;
    }

    static AdminDongleAlertRespVO toAlertRespVO(MaxLabelDongleAlertDO alert, MemberUserDO owner) {
        AdminDongleAlertRespVO vo = BeanUtils.toBean(alert, AdminDongleAlertRespVO.class);
        vo.setAlertTypeName(MaxLabelDongleAlertTypeEnum.nameOf(alert.getAlertType()));
        vo.setStatusName(MaxLabelDongleAlertStatusEnum.nameOf(alert.getStatus()));
        if (owner != null) {
            vo.setOwnerMemberMobile(maskMobile(owner.getMobile()));
        }
        return vo;
    }

    private AdminDongleOperationRespVO toOperationResp(MaxLabelDongleDO dongle) {
        return AdminDongleOperationRespVO.builder()
                .id(dongle.getId()).expireTime(dongle.getExpireTime())
                .syncStatus(dongle.getSyncStatus()).syncError(dongle.getSyncError())
                .syncTime(dongle.getSyncTime()).build();
    }

    static String maskMobile(String mobile) {
        if (mobile == null || mobile.length() < 7) {
            return mobile;
        }
        return mobile.substring(0, 3) + "****" + mobile.substring(mobile.length() - 4);
    }

}
