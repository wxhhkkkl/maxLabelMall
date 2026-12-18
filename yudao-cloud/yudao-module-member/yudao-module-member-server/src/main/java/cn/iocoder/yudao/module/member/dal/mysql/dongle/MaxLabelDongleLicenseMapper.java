package cn.iocoder.yudao.module.member.dal.mysql.dongle;

import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.mybatis.core.mapper.BaseMapperX;
import cn.iocoder.yudao.framework.mybatis.core.query.LambdaQueryWrapperX;
import cn.iocoder.yudao.module.member.dal.dataobject.dongle.MaxLabelDongleLicenseDO;
import cn.iocoder.yudao.module.member.enums.dongle.MaxLabelDongleLicenseActionEnum;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface MaxLabelDongleLicenseMapper extends BaseMapperX<MaxLabelDongleLicenseDO> {

    default MaxLabelDongleLicenseDO selectBySourceOrderItemId(Long sourceOrderItemId) {
        return selectOne(MaxLabelDongleLicenseDO::getSourceOrderItemId, sourceOrderItemId);
    }

    default List<MaxLabelDongleLicenseDO> selectListByDongleId(Long dongleId) {
        return selectList(new LambdaQueryWrapperX<MaxLabelDongleLicenseDO>()
                .eq(MaxLabelDongleLicenseDO::getDongleId, dongleId)
                .orderByDesc(MaxLabelDongleLicenseDO::getId));
    }

    default PageResult<MaxLabelDongleLicenseDO> selectPageByDongleId(PageParam pageParam, Long dongleId) {
        return selectPage(pageParam, new LambdaQueryWrapperX<MaxLabelDongleLicenseDO>()
                .eq(MaxLabelDongleLicenseDO::getDongleId, dongleId)
                .orderByDesc(MaxLabelDongleLicenseDO::getId));
    }

    /**
     * 该锁最近一笔未退款的授权/续费/调整流水（退款回滚只能回滚这一笔）。
     */
    default MaxLabelDongleLicenseDO selectLatestNonRefundedGrant(Long dongleId) {
        return selectOne(new LambdaQueryWrapperX<MaxLabelDongleLicenseDO>()
                .eq(MaxLabelDongleLicenseDO::getDongleId, dongleId)
                .eq(MaxLabelDongleLicenseDO::getRefunded, false)
                .in(MaxLabelDongleLicenseDO::getAction,
                        MaxLabelDongleLicenseActionEnum.INITIAL.getAction(),
                        MaxLabelDongleLicenseActionEnum.ORDER_RENEW.getAction(),
                        MaxLabelDongleLicenseActionEnum.ADMIN_ADJUST.getAction())
                .orderByDesc(MaxLabelDongleLicenseDO::getId)
                .last("LIMIT 1"));
    }

    default List<MaxLabelDongleLicenseDO> selectPendingSyncList(int limit) {
        return selectList(new LambdaQueryWrapperX<MaxLabelDongleLicenseDO>()
                .eq(MaxLabelDongleLicenseDO::getSyncStatus, 2)
                .eq(MaxLabelDongleLicenseDO::getRefunded, false)
                .orderByAsc(MaxLabelDongleLicenseDO::getId)
                .last("LIMIT " + limit));
    }

}
