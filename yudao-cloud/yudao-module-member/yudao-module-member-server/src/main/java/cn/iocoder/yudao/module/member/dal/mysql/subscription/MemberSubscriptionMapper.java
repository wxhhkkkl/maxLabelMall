package cn.iocoder.yudao.module.member.dal.mysql.subscription;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.member.dal.dataobject.subscription.MemberSubscriptionDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.Collection;
import java.util.List;

@Mapper
public interface MemberSubscriptionMapper extends BaseMapperX<MemberSubscriptionDO> {

    default MemberSubscriptionDO selectBySourceOrderItemId(Long sourceOrderItemId) {
        return selectOne(MemberSubscriptionDO::getSourceOrderItemId, sourceOrderItemId);
    }

    /** 赠送产生的订阅行（撤回时删它即精确还原到赠送前） */
    default MemberSubscriptionDO selectByLicenseGrantId(Long licenseGrantId) {
        return selectOne(MemberSubscriptionDO::getLicenseGrantId, licenseGrantId);
    }

    default List<MemberSubscriptionDO> selectListByMemberId(Long memberId) {
        return selectList(new LambdaQueryWrapperX<MemberSubscriptionDO>()
                .eq(MemberSubscriptionDO::getMemberId, memberId)
                .orderByAsc(MemberSubscriptionDO::getEndTime));
    }

    /** 未退款的订阅行（权益解析 / 续费起点只看这些） */
    default List<MemberSubscriptionDO> selectNonRefundedListByMemberId(Long memberId) {
        return selectList(new LambdaQueryWrapperX<MemberSubscriptionDO>()
                .eq(MemberSubscriptionDO::getMemberId, memberId)
                .eq(MemberSubscriptionDO::getRefunded, false)
                .orderByAsc(MemberSubscriptionDO::getEndTime));
    }

    default List<MemberSubscriptionDO> selectListByMemberIds(Collection<Long> memberIds) {
        return selectList(new LambdaQueryWrapperX<MemberSubscriptionDO>()
                .in(MemberSubscriptionDO::getMemberId, memberIds)
                .orderByAsc(MemberSubscriptionDO::getEndTime));
    }

    default List<MemberSubscriptionDO> selectNonRefundedListByMemberIds(Collection<Long> memberIds) {
        return selectList(new LambdaQueryWrapperX<MemberSubscriptionDO>()
                .in(MemberSubscriptionDO::getMemberId, memberIds)
                .eq(MemberSubscriptionDO::getRefunded, false)
                .orderByAsc(MemberSubscriptionDO::getEndTime));
    }

    default PageResult<MemberSubscriptionDO> selectPageByMemberId(Long memberId, PageParam pageParam) {
        return selectPage(pageParam, new LambdaQueryWrapperX<MemberSubscriptionDO>()
                .eq(MemberSubscriptionDO::getMemberId, memberId)
                .orderByDesc(MemberSubscriptionDO::getEndTime));
    }

}
