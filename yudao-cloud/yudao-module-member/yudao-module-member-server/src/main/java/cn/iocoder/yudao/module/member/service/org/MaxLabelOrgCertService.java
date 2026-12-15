package cn.iocoder.yudao.module.member.service.org;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.member.controller.app.org.vo.AppMemberOrgCertSubmitReqVO;
import cn.iocoder.yudao.module.member.dal.dataobject.org.MaxLabelOrgCertDO;

/**
 * MaxLabel 企业认证 Service
 */
public interface MaxLabelOrgCertService {

    /** 会员最近一次认证申请；没有返回 null */
    MaxLabelOrgCertDO getLatestByMember(Long memberId);

    /** 管理端分页；keyword 匹配企业名称 / 信用代码 / 申请人昵称 / 手机号 */
    PageResult<MaxLabelOrgCertDO> getPage(String keyword, Integer status, PageParam pageParam);

    /** 认证申请详情；不存在返回 null */
    MaxLabelOrgCertDO getCert(Long id);

    /** 提交 / 重新提交认证，返回新申请编号 */
    Long submit(Long memberId, AppMemberOrgCertSubmitReqVO reqVO);

    /** 审核通过：新建企业 + OWNER，返回企业编号 */
    Long approve(Long id, Long reviewerId);

    /** 审核驳回 */
    void reject(Long id, Long reviewerId, String reason);

}
