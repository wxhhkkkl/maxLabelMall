package cn.iocoder.yudao.module.member.api.org;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.member.api.org.dto.MemberOrgLicenseGrantReqDTO;
import cn.iocoder.yudao.module.member.api.org.dto.MemberOrgRespDTO;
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
@Tag(name = "RPC 服务 - MaxLabel 企业")
public interface MemberOrgApi {

    String PREFIX = ApiConstants.PREFIX + "/org";

    @GetMapping(PREFIX + "/get-by-member-id")
    @Operation(summary = "获得会员所属企业")
    @Parameter(name = "memberId", description = "会员编号", required = true)
    CommonResult<MemberOrgRespDTO> getByMemberId(@RequestParam("memberId") Long memberId);

    @PostMapping(PREFIX + "/grant-license")
    @Operation(summary = "发放企业授权批次（幂等）")
    CommonResult<Boolean> grantLicense(@RequestBody MemberOrgLicenseGrantReqDTO reqDTO);

    @GetMapping(PREFIX + "/get-seat-total")
    @Operation(summary = "获得企业当前有效席位数")
    @Parameter(name = "orgId", description = "企业编号", required = true)
    CommonResult<Integer> getSeatTotal(@RequestParam("orgId") Long orgId);

    @GetMapping(PREFIX + "/can-rollback-by-order-item")
    @Operation(summary = "判断订单项是否为企业最近一期可退款授权批次")
    @Parameter(name = "orderItemId", required = true)
    CommonResult<Boolean> canRollbackByOrderItem(@RequestParam("orderItemId") Long orderItemId);

}
