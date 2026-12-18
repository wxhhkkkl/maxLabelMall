package cn.iocoder.yudao.module.member.controller.admin.dongle;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.member.controller.admin.dongle.vo.AdminDongleAlertHandleReqVO;
import cn.iocoder.yudao.module.member.controller.admin.dongle.vo.AdminDongleAlertPageReqVO;
import cn.iocoder.yudao.module.member.controller.admin.dongle.vo.AdminDongleAlertRespVO;
import cn.iocoder.yudao.module.member.dal.dataobject.dongle.MaxLabelDongleAlertDO;
import cn.iocoder.yudao.module.member.dal.dataobject.user.MemberUserDO;
import cn.iocoder.yudao.module.member.dal.mysql.user.MemberUserMapper;
import cn.iocoder.yudao.module.member.service.dongle.MaxLabelDongleAlertService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertMap;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertSet;
import static cn.iocoder.yudao.module.member.controller.admin.dongle.MaxLabelDongleController.toAlertRespVO;
import static cn.iocoder.yudao.module.member.enums.ErrorCodeConstants.MEMBER_DONGLE_ALERT_NOT_FOUND;

@Tag(name = "管理后台 - MaxLabel 加密狗告警")
@RestController
@RequestMapping("/member/dongle/alert")
@Validated
public class MaxLabelDongleAlertController {

    @Resource
    private MaxLabelDongleAlertService alertService;
    @Resource
    private MemberUserMapper memberUserMapper;

    @GetMapping("/page")
    @Operation(summary = "告警分页")
    @PreAuthorize("@ss.hasPermission('member:dongle:alert:query')")
    public CommonResult<PageResult<AdminDongleAlertRespVO>> getPage(@Valid AdminDongleAlertPageReqVO reqVO) {
        PageResult<MaxLabelDongleAlertDO> page = alertService.getAlertPage(reqVO);
        Set<Long> memberIds = convertSet(page.getList(), MaxLabelDongleAlertDO::getOwnerMemberId, Objects::nonNull);
        Map<Long, MemberUserDO> memberMap = memberIds.isEmpty() ? Map.of()
                : convertMap(memberUserMapper.selectBatchIds(memberIds), MemberUserDO::getId);
        List<AdminDongleAlertRespVO> list = page.getList().stream()
                .map(alert -> toAlertRespVO(alert, memberMap.get(alert.getOwnerMemberId())))
                .toList();
        return success(new PageResult<>(list, page.getTotal()));
    }

    @GetMapping("/get")
    @Operation(summary = "告警详情")
    @Parameter(name = "id", description = "编号", required = true)
    @PreAuthorize("@ss.hasPermission('member:dongle:alert:query')")
    public CommonResult<AdminDongleAlertRespVO> get(@RequestParam("id") Long id) {
        MaxLabelDongleAlertDO alert = alertService.getAlert(id);
        if (alert == null) {
            throw exception(MEMBER_DONGLE_ALERT_NOT_FOUND);
        }
        MemberUserDO owner = alert.getOwnerMemberId() == null ? null
                : memberUserMapper.selectById(alert.getOwnerMemberId());
        return success(toAlertRespVO(alert, owner));
    }

    @PostMapping("/handle")
    @Operation(summary = "处理/忽略告警")
    @PreAuthorize("@ss.hasPermission('member:dongle:alert:handle')")
    public CommonResult<Boolean> handle(@Valid @RequestBody AdminDongleAlertHandleReqVO reqVO) {
        alertService.handleAlert(reqVO.getId(), reqVO.getAction(), reqVO.getRemark(),
                SecurityFrameworkUtils.getLoginUserId());
        return success(true);
    }

}
