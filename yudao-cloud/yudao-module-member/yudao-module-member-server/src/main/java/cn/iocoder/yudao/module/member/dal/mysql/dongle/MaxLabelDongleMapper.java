package cn.iocoder.yudao.module.member.dal.mysql.dongle;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.member.dal.dataobject.dongle.MaxLabelDongleDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface MaxLabelDongleMapper extends BaseMapperX<MaxLabelDongleDO> {

    default MaxLabelDongleDO selectByLockNo(String lockNo) {
        return selectOne(MaxLabelDongleDO::getLockNo, lockNo);
    }

    default MaxLabelDongleDO selectByIdForUpdate(Long id) {
        return selectOneForUpdate(MaxLabelDongleDO::getId, id);
    }

    default List<MaxLabelDongleDO> selectListByOwner(Long ownerMemberId) {
        return selectList(new LambdaQueryWrapperX<MaxLabelDongleDO>()
                .eq(MaxLabelDongleDO::getOwnerMemberId, ownerMemberId)
                .orderByAsc(MaxLabelDongleDO::getExpireTime)
                .orderByAsc(MaxLabelDongleDO::getId));
    }

    default List<MaxLabelDongleDO> selectListByStatuses(List<Integer> statuses) {
        return selectList(new LambdaQueryWrapperX<MaxLabelDongleDO>()
                .in(MaxLabelDongleDO::getStatus, statuses));
    }

}
