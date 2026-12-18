package cn.iocoder.yudao.module.member.service.dongle;

import cn.iocoder.yudao.module.member.controller.app.dongle.vo.AppDongleDetailRespVO;
import cn.iocoder.yudao.module.member.controller.app.dongle.vo.AppDongleReportReqVO;
import cn.iocoder.yudao.module.member.controller.app.dongle.vo.AppDongleReportRespVO;
import cn.iocoder.yudao.module.member.controller.app.dongle.vo.AppDongleRespVO;

import java.util.List;

public interface MaxLabelDongleReportService {

    AppDongleReportRespVO report(AppDongleReportReqVO reqVO, Long loginMemberId);

    List<AppDongleRespVO> getMyDongles(Long memberId);

    AppDongleDetailRespVO getMyDongleDetail(Long memberId, Long id);

    void scanExpiringAndOverdue();

    void retryFailedSync();

}
