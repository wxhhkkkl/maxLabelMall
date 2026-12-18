package cn.iocoder.yudao.module.member.service.dongle;

import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.member.controller.admin.dongle.vo.AdminDongleAlertPageReqVO;
import cn.iocoder.yudao.module.member.dal.dataobject.dongle.MaxLabelDongleAlertDO;
import cn.iocoder.yudao.module.member.enums.dongle.MaxLabelDongleAlertTypeEnum;

import java.util.List;

public interface MaxLabelDongleAlertService {

    MaxLabelDongleAlertDO record(String lockNo, Long dongleId, Long ownerMemberId,
                                 MaxLabelDongleAlertTypeEnum type, String detail);

    void autoResolve(String lockNo, MaxLabelDongleAlertTypeEnum type, String detail);

    void handleAlert(Long id, String action, String remark, Long operatorId);

    MaxLabelDongleAlertDO getAlert(Long id);

    PageResult<MaxLabelDongleAlertDO> getAlertPage(AdminDongleAlertPageReqVO reqVO);

    List<MaxLabelDongleAlertDO> getListByDongleId(Long dongleId);

    long countPending();

    long countPendingByLockNo(String lockNo);

}
