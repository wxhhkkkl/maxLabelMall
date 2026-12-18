package cn.iocoder.yudao.module.member.api.dongle;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.module.member.api.dongle.dto.MemberDongleGrantReqDTO;
import cn.iocoder.yudao.module.member.api.dongle.dto.MemberDongleRespDTO;
import cn.iocoder.yudao.module.member.service.dongle.MaxLabelDongleService;
import jakarta.annotation.Resource;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.RestController;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;

@RestController
@Validated
public class MemberDongleApiImpl implements MemberDongleApi {

    @Resource
    private MaxLabelDongleService dongleService;

    @Override
    public CommonResult<MemberDongleRespDTO> getForMember(Long dongleId, Long memberId) {
        return success(dongleService.getForMember(dongleId, memberId));
    }

    @Override
    public CommonResult<MemberDongleRespDTO> get(Long dongleId) {
        return success(dongleService.getDto(dongleId));
    }

    @Override
    public CommonResult<Boolean> grantByOrder(MemberDongleGrantReqDTO reqDTO) {
        return success(dongleService.grantByOrder(reqDTO));
    }

    @Override
    public CommonResult<Boolean> canRollbackByOrderItem(Long orderItemId) {
        return success(dongleService.canRollbackByOrderItem(orderItemId));
    }

    @Override
    public CommonResult<Boolean> rollbackByOrderItem(Long orderItemId, String reason) {
        return success(dongleService.rollbackByOrderItem(orderItemId, reason));
    }

}
