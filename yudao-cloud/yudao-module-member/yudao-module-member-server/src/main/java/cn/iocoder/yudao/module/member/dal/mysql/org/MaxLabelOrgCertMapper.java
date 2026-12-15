package cn.iocoder.yudao.module.member.dal.mysql.org;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.member.dal.dataobject.org.MaxLabelOrgCertDO;
import cn.iocoder.yudao.module.member.enums.org.MaxLabelOrgCertStatusEnum;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import org.apache.ibatis.annotations.Mapper;

import java.time.LocalDateTime;
import java.util.Collection;

@Mapper
public interface MaxLabelOrgCertMapper extends BaseMapperX<MaxLabelOrgCertDO> {

    default MaxLabelOrgCertDO selectLatestByMemberId(Long memberId) {
        return selectOne(new LambdaQueryWrapperX<MaxLabelOrgCertDO>()
                .eq(MaxLabelOrgCertDO::getMemberId, memberId)
                .orderByDesc(MaxLabelOrgCertDO::getCreateTime)
                .orderByDesc(MaxLabelOrgCertDO::getId)
                .last("LIMIT 1"));
    }

    default MaxLabelOrgCertDO selectPendingByMemberId(Long memberId) {
        return selectOne(new LambdaQueryWrapperX<MaxLabelOrgCertDO>()
                .eq(MaxLabelOrgCertDO::getMemberId, memberId)
                .eq(MaxLabelOrgCertDO::getStatus, MaxLabelOrgCertStatusEnum.PENDING.getStatus())
                .last("LIMIT 1"));
    }

    default PageResult<MaxLabelOrgCertDO> selectPage(String keyword, Collection<Long> memberIds,
                                                     Integer status, PageParam pageParam) {
        LambdaQueryWrapperX<MaxLabelOrgCertDO> wrapper = new LambdaQueryWrapperX<MaxLabelOrgCertDO>()
                .eqIfPresent(MaxLabelOrgCertDO::getStatus, status);
        if (StrUtil.isNotBlank(keyword)) {
            String value = keyword.trim();
            wrapper.and(w -> {
                w.like(MaxLabelOrgCertDO::getEnterpriseName, value)
                        .or().like(MaxLabelOrgCertDO::getCreditCode, value);
                if (CollUtil.isNotEmpty(memberIds)) {
                    w.or().in(MaxLabelOrgCertDO::getMemberId, memberIds);
                }
            });
        }
        wrapper.orderByDesc(MaxLabelOrgCertDO::getCreateTime)
                .orderByDesc(MaxLabelOrgCertDO::getId);
        return selectPage(pageParam, wrapper);
    }

    /** 审核用：锁定申请行 */
    default MaxLabelOrgCertDO selectByIdForUpdate(Long id) {
        return selectOne(new LambdaQueryWrapperX<MaxLabelOrgCertDO>()
                .eq(MaxLabelOrgCertDO::getId, id)
                .last("FOR UPDATE"));
    }

    /** 只有「待审核」能被改为通过；返回影响行数，0 = 已被其他审核抢先 */
    default int updateToApproved(Long id, Long orgId, Long reviewerId, LocalDateTime reviewTime) {
        return update(new MaxLabelOrgCertDO()
                        .setStatus(MaxLabelOrgCertStatusEnum.APPROVED.getStatus())
                        .setOrgId(orgId)
                        .setReviewerId(reviewerId)
                        .setReviewTime(reviewTime),
                new LambdaUpdateWrapper<MaxLabelOrgCertDO>()
                        .eq(MaxLabelOrgCertDO::getId, id)
                        .eq(MaxLabelOrgCertDO::getStatus, MaxLabelOrgCertStatusEnum.PENDING.getStatus()));
    }

    /** 只有「待审核」能被改为驳回；返回影响行数，0 = 已被其他审核抢先 */
    default int updateToRejected(Long id, Long reviewerId, LocalDateTime reviewTime, String reason) {
        return update(new MaxLabelOrgCertDO()
                        .setStatus(MaxLabelOrgCertStatusEnum.REJECTED.getStatus())
                        .setReviewerId(reviewerId)
                        .setReviewTime(reviewTime)
                        .setRejectReason(reason),
                new LambdaUpdateWrapper<MaxLabelOrgCertDO>()
                        .eq(MaxLabelOrgCertDO::getId, id)
                        .eq(MaxLabelOrgCertDO::getStatus, MaxLabelOrgCertStatusEnum.PENDING.getStatus()));
    }

}
