package cn.iocoder.yudao.module.member.controller.app.org;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.member.controller.app.org.vo.AppMemberOrgCertRespVO;
import cn.iocoder.yudao.module.member.controller.app.org.vo.AppMemberOrgCertSubmitReqVO;
import cn.iocoder.yudao.module.member.service.org.MaxLabelOrgCertService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@Tag(name = "用户 App - MaxLabel 企业认证")
@RestController
@RequestMapping("/member/org/certification")
@Validated
public class AppMemberOrgCertController {

    @Resource
    private MaxLabelOrgCertService certService;

    @GetMapping("/get")
    @Operation(summary = "获得我的最近一次企业认证申请")
    public CommonResult<AppMemberOrgCertRespVO> get() {
        Long memberId = SecurityFrameworkUtils.getLoginUserId();
        return success(BeanUtils.toBean(certService.getLatestByMember(memberId), AppMemberOrgCertRespVO.class));
    }

    @PostMapping("/submit")
    @Operation(summary = "提交 / 重新提交企业认证申请")
    public CommonResult<Long> submit(@Valid @RequestBody AppMemberOrgCertSubmitReqVO reqVO) {
        return success(certService.submit(SecurityFrameworkUtils.getLoginUserId(), reqVO));
    }

}
