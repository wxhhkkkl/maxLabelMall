package cn.iocoder.yudao.module.trade.controller.app.order;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.trade.controller.app.order.vo.AppAgentPayLinkRespVO;
import cn.iocoder.yudao.module.trade.controller.app.order.vo.AppAgentPayLinkSubmitReqVO;
import cn.iocoder.yudao.module.trade.controller.app.order.vo.AppAgentPayLinkSubmitRespVO;
import cn.iocoder.yudao.module.trade.service.order.AgentPayLinkService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.Parameters;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.annotation.security.PermitAll;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

/**
 * 用户 APP - 代客订单微信支付链接（051）
 *
 * ⚠️ **公开接口，不需要登录**：拿到链接的任何人可支付（所有者 2026-12-03 拍板）。
 * 权限由链接令牌裁决 —— 令牌随机、唯一；详情不返回客户隐私信息。
 */
@Tag(name = "用户 APP - 代客订单微信支付链接")
@RestController
@RequestMapping("/trade/order/agent-pay-link")
@Validated
public class AppAgentPayLinkController {

    @Resource
    private AgentPayLinkService agentPayLinkService;

    @GetMapping("/get")
    @Operation(summary = "获得支付链接订单详情")
    @Parameters({
            @Parameter(name = "token", description = "支付链接令牌", required = true),
            @Parameter(name = "sync", description = "是否同步支付结果", example = "true")
    })
    @PermitAll
    public CommonResult<AppAgentPayLinkRespVO> getPayLinkOrder(
            @RequestParam("token") String token,
            @RequestParam(value = "sync", required = false) Boolean sync) {
        return success(agentPayLinkService.getPayLinkOrder(token, sync));
    }

    @PostMapping("/submit")
    @Operation(summary = "提交微信 JSAPI 支付")
    @PermitAll
    public CommonResult<AppAgentPayLinkSubmitRespVO> submitPayLink(
            @Valid @RequestBody AppAgentPayLinkSubmitReqVO reqVO) {
        return success(agentPayLinkService.submitPayLink(reqVO.getToken(), reqVO.getCode(), reqVO.getState()));
    }

}
