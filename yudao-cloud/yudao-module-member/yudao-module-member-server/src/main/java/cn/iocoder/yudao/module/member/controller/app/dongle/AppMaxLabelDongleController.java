package cn.iocoder.yudao.module.member.controller.app.dongle;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.member.controller.app.dongle.vo.AppDongleDetailRespVO;
import cn.iocoder.yudao.module.member.controller.app.dongle.vo.AppDongleReportReqVO;
import cn.iocoder.yudao.module.member.controller.app.dongle.vo.AppDongleReportRespVO;
import cn.iocoder.yudao.module.member.controller.app.dongle.vo.AppDongleRespVO;
import cn.iocoder.yudao.module.member.service.dongle.MaxLabelDongleReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.annotation.security.PermitAll;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "用户 App - MaxLabel 我的加密狗")
@RestController
@RequestMapping("/member/dongle")
@Validated
public class AppMaxLabelDongleController {

    @Resource
    private MaxLabelDongleReportService reportService;

    @GetMapping("/list")
    @Operation(summary = "我的加密狗列表")
    public CommonResult<List<AppDongleRespVO>> getList() {
        Long memberId = SecurityFrameworkUtils.getLoginUserId();
        return success(reportService.getMyDongles(memberId));
    }

    @GetMapping("/get")
    @Operation(summary = "我的加密狗详情")
    @Parameter(name = "id", description = "编号", required = true)
    public CommonResult<AppDongleDetailRespVO> get(@RequestParam("id") Long id) {
        Long memberId = SecurityFrameworkUtils.getLoginUserId();
        return success(reportService.getMyDongleDetail(memberId, id));
    }

    @PostMapping("/report")
    @Operation(summary = "桌面端上报锁状态（免登录）")
    @PermitAll
    public CommonResult<AppDongleReportRespVO> report(@Valid @RequestBody AppDongleReportReqVO reqVO) {
        Long memberId = SecurityFrameworkUtils.getLoginUserId();
        return success(reportService.report(reqVO, memberId));
    }

}
