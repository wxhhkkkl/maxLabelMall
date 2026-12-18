package cn.iocoder.yudao.module.member.dal.mysql.dongle;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.member.dal.dataobject.dongle.MaxLabelDongleAlertDO;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface MaxLabelDongleAlertMapper extends BaseMapperX<MaxLabelDongleAlertDO> {

    default MaxLabelDongleAlertDO selectPendingByLockNoAndType(String lockNo, String alertType) {
        return selectOne(new LambdaQueryWrapperX<MaxLabelDongleAlertDO>()
                .eq(MaxLabelDongleAlertDO::getLockNo, lockNo)
                .eq(MaxLabelDongleAlertDO::getAlertType, alertType)
                .eq(MaxLabelDongleAlertDO::getStatus, 0)
                .orderByDesc(MaxLabelDongleAlertDO::getId)
                .last("LIMIT 1"));
    }

    default List<MaxLabelDongleAlertDO> selectListByDongleId(Long dongleId) {
        return selectList(new LambdaQueryWrapperX<MaxLabelDongleAlertDO>()
                .eq(MaxLabelDongleAlertDO::getDongleId, dongleId)
                .orderByDesc(MaxLabelDongleAlertDO::getLastTime)
                .last("LIMIT 20"));
    }

    default List<MaxLabelDongleAlertDO> selectPendingListByType(String alertType) {
        return selectList(new LambdaQueryWrapperX<MaxLabelDongleAlertDO>()
                .eq(MaxLabelDongleAlertDO::getAlertType, alertType)
                .eq(MaxLabelDongleAlertDO::getStatus, 0));
    }

}
