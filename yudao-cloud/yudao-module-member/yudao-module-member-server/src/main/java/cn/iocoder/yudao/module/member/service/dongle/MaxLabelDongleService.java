package cn.iocoder.yudao.module.member.service.dongle;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.member.api.dongle.dto.MemberDongleGrantReqDTO;
import cn.iocoder.yudao.module.member.api.dongle.dto.MemberDongleRespDTO;
import cn.iocoder.yudao.module.member.controller.admin.dongle.vo.AdminDongleCreateReqVO;
import cn.iocoder.yudao.module.member.controller.admin.dongle.vo.AdminDongleGrantReqVO;
import cn.iocoder.yudao.module.member.controller.admin.dongle.vo.AdminDongleOperationRespVO;
import cn.iocoder.yudao.module.member.controller.admin.dongle.vo.AdminDonglePageReqVO;
import cn.iocoder.yudao.module.member.controller.admin.dongle.vo.AdminDongleSummaryRespVO;
import cn.iocoder.yudao.module.member.controller.admin.dongle.vo.AdminDongleUpdateReqVO;
import cn.iocoder.yudao.module.member.dal.dataobject.dongle.MaxLabelDongleBindLogDO;
import cn.iocoder.yudao.module.member.dal.dataobject.dongle.MaxLabelDongleDO;
import cn.iocoder.yudao.module.member.dal.dataobject.dongle.MaxLabelDongleLicenseDO;

import java.util.List;

public interface MaxLabelDongleService {

    Long createDongle(AdminDongleCreateReqVO reqVO, Long operatorId);

    void updateRemark(AdminDongleUpdateReqVO reqVO);

    void bind(Long id, Long memberId, String reason, Long operatorId);

    void unbind(Long id, String reason, Long operatorId);

    void updateStatus(Long id, Integer status, String reason, Long operatorId);

    AdminDongleOperationRespVO grant(AdminDongleGrantReqVO reqVO, Long operatorId);

    AdminDongleOperationRespVO retrySync(Long id, Long operatorId);

    PageResult<MaxLabelDongleDO> getPage(AdminDonglePageReqVO reqVO);

    AdminDongleSummaryRespVO getSummary();

    MaxLabelDongleDO getDongle(Long id);

    List<MaxLabelDongleLicenseDO> getLicenses(Long dongleId);

    PageResult<MaxLabelDongleLicenseDO> getLicensePage(Long dongleId, cn.iocoder.yudao.framework.common.pojo.PageParam pageParam);

    List<MaxLabelDongleBindLogDO> getBindLogs(Long dongleId);

    List<MaxLabelDongleDO> getSimpleList(Long ownerMemberId);

    List<MaxLabelDongleDO> getMyDongles(Long memberId);

    MemberDongleRespDTO getForMember(Long dongleId, Long memberId);

    MemberDongleRespDTO getDto(Long dongleId);

    boolean grantByOrder(MemberDongleGrantReqDTO reqDTO);

    boolean canRollbackByOrderItem(Long orderItemId);

    boolean rollbackByOrderItem(Long orderItemId, String reason);

}
