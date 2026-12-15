package cn.iocoder.yudao.module.member.service.org;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.module.member.api.org.dto.MemberOrgRespDTO;
import cn.iocoder.yudao.module.member.dal.dataobject.org.MaxLabelOrgDO;

/**
 * MaxLabel 企业 Service
 */
public interface MaxLabelOrgService {

    Long createOrg(String name, Long ownerMemberId, String remark);

    /**
     * 创建企业，并写入统一社会信用代码（企业认证通过时使用）。
     *
     * @param creditCode 统一社会信用代码；运营手工建档传 null
     */
    Long createOrg(String name, Long ownerMemberId, String remark, String creditCode);

    void updateOrg(Long id, String name, String remark);

    void updateStatus(Long id, Integer status);

    MaxLabelOrgDO getOrg(Long id);

    MaxLabelOrgDO validateOrgEnabled(Long id);

    PageResult<MaxLabelOrgDO> getOrgPage(String name, Integer status, PageParam pageParam);

    /** 会员所属企业；未加入任何企业时返回 null */
    MemberOrgRespDTO getMemberOrg(Long memberId);

    /** 要求当前会员是启用企业的 OWNER/ADMIN，否则抛业务错 */
    MemberOrgRespDTO requireOrgAdmin(Long memberId);

    /** 锁企业行并校验启用状态 */
    MaxLabelOrgDO lockOrg(Long id);

    /**
     * 解散企业：仅当企业只剩 OWNER 一人时允许。
     *
     * 软删除企业主体（保留授权批次/订单/共享内容留档），释放席位并删除成员关系。
     *
     * @param id         企业编号
     * @param operatorId 操作人（后台 system_users.id）
     */
    void dissolveOrg(Long id, Long operatorId);

}
