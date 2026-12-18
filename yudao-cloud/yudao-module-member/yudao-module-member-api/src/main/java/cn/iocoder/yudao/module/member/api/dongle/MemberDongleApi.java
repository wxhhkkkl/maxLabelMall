package cn.iocoder.yudao.module.member.api.dongle;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.member.api.dongle.dto.MemberDongleGrantReqDTO;
import cn.iocoder.yudao.module.member.api.dongle.dto.MemberDongleRespDTO;
import cn.iocoder.yudao.module.member.enums.ApiConstants;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name = ApiConstants.NAME)
@Tag(name = "RPC 服务 - MaxLabel 加密狗")
public interface MemberDongleApi {

    String PREFIX = ApiConstants.PREFIX + "/dongle";

    @GetMapping(PREFIX + "/get-for-member")
    @Operation(summary = "获得会员名下可用加密狗（校验归属与状态）")
    CommonResult<MemberDongleRespDTO> getForMember(@RequestParam("dongleId") Long dongleId,
                                                   @RequestParam("memberId") Long memberId);

    @GetMapping(PREFIX + "/get")
    @Operation(summary = "获得加密狗信息")
    CommonResult<MemberDongleRespDTO> get(@RequestParam("dongleId") Long dongleId);

    @PostMapping(PREFIX + "/grant-by-order")
    @Operation(summary = "加密狗订单续期（幂等）")
    CommonResult<Boolean> grantByOrder(@RequestBody MemberDongleGrantReqDTO reqDTO);

    @GetMapping(PREFIX + "/can-rollback-by-order-item")
    @Operation(summary = "判断订单项是否为最近一笔可退加密狗授权")
    CommonResult<Boolean> canRollbackByOrderItem(@RequestParam("orderItemId") Long orderItemId);

    @PostMapping(PREFIX + "/rollback-by-order-item")
    @Operation(summary = "全额退款回滚加密狗授权")
    CommonResult<Boolean> rollbackByOrderItem(@RequestParam("orderItemId") Long orderItemId,
                                              @RequestParam("reason") String reason);

}
