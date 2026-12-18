package cn.iocoder.yudao.module.member.dal.mysql.dongle;

import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.member.dal.dataobject.dongle.MaxLabelDongleBindLogDO;
import cn.iocoder.yudao.module.member.enums.dongle.MaxLabelDongleBindActionEnum;
import org.apache.ibatis.annotations.Mapper;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface MaxLabelDongleBindLogMapper extends BaseMapperX<MaxLabelDongleBindLogDO> {

    default List<MaxLabelDongleBindLogDO> selectListByDongleId(Long dongleId) {
        return selectList(new LambdaQueryWrapperX<MaxLabelDongleBindLogDO>()
                .eq(MaxLabelDongleBindLogDO::getDongleId, dongleId)
                .orderByDesc(MaxLabelDongleBindLogDO::getId));
    }

    default long countBindSince(Long dongleId, LocalDateTime since) {
        return selectCount(new LambdaQueryWrapperX<MaxLabelDongleBindLogDO>()
                .eq(MaxLabelDongleBindLogDO::getDongleId, dongleId)
                .in(MaxLabelDongleBindLogDO::getAction,
                        MaxLabelDongleBindActionEnum.BIND.getAction(),
                        MaxLabelDongleBindActionEnum.REBIND.getAction())
                .ge(MaxLabelDongleBindLogDO::getCreateTime, since));
    }

}
