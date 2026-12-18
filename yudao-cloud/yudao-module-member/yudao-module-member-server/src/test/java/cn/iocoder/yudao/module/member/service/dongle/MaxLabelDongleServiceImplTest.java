package cn.iocoder.yudao.module.member.service.dongle;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.module.member.api.dongle.dto.MemberDongleGrantReqDTO;
import cn.iocoder.yudao.module.member.controller.admin.dongle.vo.AdminDongleCreateReqVO;
import cn.iocoder.yudao.module.member.controller.admin.dongle.vo.AdminDongleUpdateReqVO;
import cn.iocoder.yudao.module.member.dal.dataobject.dongle.MaxLabelDongleBindLogDO;
import cn.iocoder.yudao.module.member.dal.dataobject.dongle.MaxLabelDongleDO;
import cn.iocoder.yudao.module.member.dal.dataobject.dongle.MaxLabelDongleLicenseDO;
import cn.iocoder.yudao.module.member.dal.dataobject.user.MemberUserDO;
import cn.iocoder.yudao.module.member.dal.mysql.dongle.MaxLabelDongleAlertMapper;
import cn.iocoder.yudao.module.member.dal.mysql.dongle.MaxLabelDongleBindLogMapper;
import cn.iocoder.yudao.module.member.dal.mysql.dongle.MaxLabelDongleLicenseMapper;
import cn.iocoder.yudao.module.member.dal.mysql.dongle.MaxLabelDongleMapper;
import cn.iocoder.yudao.module.member.dal.mysql.user.MemberUserMapper;
import cn.iocoder.yudao.module.member.enums.dongle.MaxLabelDongleAlertTypeEnum;
import cn.iocoder.yudao.module.member.enums.dongle.MaxLabelDongleBindActionEnum;
import cn.iocoder.yudao.module.member.enums.dongle.MaxLabelDongleLicenseActionEnum;
import cn.iocoder.yudao.module.member.enums.dongle.MaxLabelDongleStatusEnum;
import cn.iocoder.yudao.module.member.enums.dongle.MaxLabelDongleSyncStatusEnum;
import cn.iocoder.yudao.module.member.service.dongle.virbox.VirboxLicenseClient;
import cn.iocoder.yudao.module.member.service.dongle.virbox.VirboxSyncResult;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static cn.iocoder.yudao.module.member.enums.ErrorCodeConstants.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class MaxLabelDongleServiceImplTest {

    @Mock
    private MaxLabelDongleMapper dongleMapper;
    @Mock
    private MaxLabelDongleLicenseMapper licenseMapper;
    @Mock
    private MaxLabelDongleBindLogMapper bindLogMapper;
    @Mock
    private MaxLabelDongleAlertMapper alertMapper;
    @Mock
    private MemberUserMapper memberUserMapper;
    @Mock
    private MaxLabelDongleAlertService alertService;
    @Mock
    private VirboxLicenseClient virboxLicenseClient;
    @Spy
    private MaxLabelDongleProperties properties = new MaxLabelDongleProperties();
    @InjectMocks
    private MaxLabelDongleServiceImpl service;

    @BeforeAll
    static void initTableInfo() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, MaxLabelDongleDO.class);
        TableInfoHelper.initTableInfo(assistant, MaxLabelDongleLicenseDO.class);
    }

    private MaxLabelDongleDO dongle(Long owner, LocalDateTime expire) {
        return MaxLabelDongleDO.builder()
                .id(1L).lockNo("A7F900000001").ownerMemberId(owner)
                .status(MaxLabelDongleStatusEnum.NORMAL.getStatus())
                .edition("enterprise")
                .startTime(LocalDateTime.now().minusDays(1))
                .expireTime(expire)
                .syncStatus(MaxLabelDongleSyncStatusEnum.SUCCESS.getStatus())
                .build();
    }

    @Test
    void createDongle_rejectsDuplicateLockNo() {
        when(dongleMapper.selectByLockNo("A7F900000001")).thenReturn(dongle(1L, null));
        AdminDongleCreateReqVO req = new AdminDongleCreateReqVO();
        req.setLockNo(" a7f9 0000 0001 ");

        ServiceException ex = assertThrows(ServiceException.class, () -> service.createDongle(req, 7L));
        assertEquals(MEMBER_DONGLE_LOCK_NO_EXISTS.getCode(), ex.getCode());
    }

    @Test
    void createDongle_normalizesAndGrantsInitial() {
        AdminDongleCreateReqVO req = new AdminDongleCreateReqVO();
        req.setLockNo(" a7f9 0000 0001 ");
        req.setOwnerMemberId(1001L);
        req.setGrantMode("PERIOD");
        req.setPeriodMonths(12);
        req.setReason("首期");
        when(memberUserMapper.selectById(1001L)).thenReturn(MemberUserDO.builder().id(1001L).build());
        when(virboxLicenseClient.publish(anyString(), any(), any(), any()))
                .thenReturn(VirboxSyncResult.ok("guid-1"));

        service.createDongle(req, 7L);

        ArgumentCaptor<MaxLabelDongleDO> dongleCaptor = ArgumentCaptor.forClass(MaxLabelDongleDO.class);
        verify(dongleMapper).insert(dongleCaptor.capture());
        assertEquals("A7F900000001", dongleCaptor.getValue().getLockNo());
        assertEquals(1001L, dongleCaptor.getValue().getOwnerMemberId());
        assertNotNull(dongleCaptor.getValue().getExpireTime());
        ArgumentCaptor<MaxLabelDongleBindLogDO> bindCaptor = ArgumentCaptor.forClass(MaxLabelDongleBindLogDO.class);
        verify(bindLogMapper).insert(bindCaptor.capture());
        assertEquals(MaxLabelDongleBindActionEnum.BIND.getAction(), bindCaptor.getValue().getAction());
        ArgumentCaptor<MaxLabelDongleLicenseDO> licenseCaptor = ArgumentCaptor.forClass(MaxLabelDongleLicenseDO.class);
        verify(licenseMapper).insert(licenseCaptor.capture());
        assertEquals(MaxLabelDongleLicenseActionEnum.INITIAL.getAction(), licenseCaptor.getValue().getAction());
        assertEquals(12, licenseCaptor.getValue().getPeriodMonths());
        verify(virboxLicenseClient).ensureAutoUpgrade("A7F900000001");
        verify(virboxLicenseClient).publish(eq("A7F900000001"), any(), any(), eq("首期"));
        assertEquals(MaxLabelDongleSyncStatusEnum.SUCCESS.getStatus(), licenseCaptor.getValue().getSyncStatus());
        verify(alertService).autoResolve(eq("A7F900000001"), eq(MaxLabelDongleAlertTypeEnum.SYNC_FAILED), anyString());
    }

    @Test
    void createDongle_invalidLockNoRejected() {
        AdminDongleCreateReqVO req = new AdminDongleCreateReqVO();
        req.setLockNo("bad-lock!");
        ServiceException ex = assertThrows(ServiceException.class, () -> service.createDongle(req, 7L));
        assertEquals(MEMBER_DONGLE_LOCK_NO_INVALID.getCode(), ex.getCode());
    }

    @Test
    void grantByOrder_isIdempotentPerOrderItem() {
        MemberDongleGrantReqDTO req = new MemberDongleGrantReqDTO();
        req.setDongleId(1L);
        req.setMemberId(1001L);
        req.setOrderItemId(9001L);
        req.setPeriodMonths(12);
        when(licenseMapper.selectBySourceOrderItemId(9001L))
                .thenReturn(MaxLabelDongleLicenseDO.builder().id(5L).build());

        assertTrue(service.grantByOrder(req));
        verify(licenseMapper, never()).insert(any(MaxLabelDongleLicenseDO.class));
        verifyNoInteractions(virboxLicenseClient);
    }

    @Test
    void grantByOrder_extendsExpiryAndPublishes() {
        MemberDongleGrantReqDTO req = new MemberDongleGrantReqDTO();
        req.setDongleId(1L);
        req.setMemberId(1001L);
        req.setOrderId(800L);
        req.setOrderItemId(9001L);
        req.setOrderNo("o800");
        req.setPeriodMonths(12);
        LocalDateTime expire = LocalDateTime.now().plusMonths(6).withHour(0).withMinute(0).withSecond(0).withNano(0).plusDays(1);
        MaxLabelDongleDO dongle = dongle(1001L, expire);
        when(dongleMapper.selectByIdForUpdate(1L)).thenReturn(dongle);
        when(virboxLicenseClient.publish(eq("A7F900000001"), any(), any(), any()))
                .thenReturn(VirboxSyncResult.ok("guid-2"));

        assertTrue(service.grantByOrder(req));

        ArgumentCaptor<MaxLabelDongleLicenseDO> captor = ArgumentCaptor.forClass(MaxLabelDongleLicenseDO.class);
        verify(licenseMapper).insert(captor.capture());
        MaxLabelDongleLicenseDO license = captor.getValue();
        assertEquals(MaxLabelDongleLicenseActionEnum.ORDER_RENEW.getAction(), license.getAction());
        assertEquals(expire, license.getPrevEndTime());
        LocalDateTime expectedEnd = expire.toLocalDate().minusDays(1).plusMonths(12).plusDays(1).atStartOfDay();
        assertEquals(expectedEnd, license.getEndTime());
        verify(virboxLicenseClient).publish(eq("A7F900000001"), any(), eq(expectedEnd), anyString());
        verify(alertService).autoResolve(eq("A7F900000001"),
                eq(MaxLabelDongleAlertTypeEnum.EXPIRING_SOON), anyString());
    }

    @Test
    void rollbackByOrderItem_rejectsNotLatest() {
        MaxLabelDongleLicenseDO target = MaxLabelDongleLicenseDO.builder()
                .id(10L).dongleId(1L).sourceOrderItemId(9001L).refunded(false).build();
        MaxLabelDongleLicenseDO latest = MaxLabelDongleLicenseDO.builder()
                .id(11L).dongleId(1L).refunded(false).build();
        when(licenseMapper.selectBySourceOrderItemId(9001L)).thenReturn(target);
        when(licenseMapper.selectLatestNonRefundedGrant(1L)).thenReturn(latest);

        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.rollbackByOrderItem(9001L, "退款"));
        assertEquals(MEMBER_DONGLE_REFUND_NOT_LATEST.getCode(), ex.getCode());
    }

    @Test
    void getForMember_rejectsOtherOwner() {
        when(dongleMapper.selectById(1L)).thenReturn(dongle(1001L, LocalDateTime.now().plusDays(10)));
        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.getForMember(1L, 2002L));
        assertEquals(MEMBER_DONGLE_NOT_OWNER.getCode(), ex.getCode());
    }

    @Test
    void getForMember_rejectsDisabled() {
        MaxLabelDongleDO dongle = dongle(1001L, LocalDateTime.now().plusDays(10));
        dongle.setStatus(MaxLabelDongleStatusEnum.DISABLED.getStatus());
        when(dongleMapper.selectById(1L)).thenReturn(dongle);
        ServiceException ex = assertThrows(ServiceException.class,
                () -> service.getForMember(1L, 1001L));
        assertEquals(MEMBER_DONGLE_DISABLED.getCode(), ex.getCode());
    }

    @Test
    void bind_rebindTriggersFrequentAlert() {
        MaxLabelDongleDO dongle = dongle(1001L, LocalDateTime.now().plusDays(10));
        when(dongleMapper.selectByIdForUpdate(1L)).thenReturn(dongle);
        when(memberUserMapper.selectById(2002L)).thenReturn(MemberUserDO.builder().id(2002L).build());
        // 新插入的日志之后计数达到阈值
        when(bindLogMapper.countBindSince(eq(1L), any())).thenReturn(3L);
        properties.setRebindWindowDays(30);
        properties.setRebindMaxTimes(3);

        service.bind(1L, 2002L, "换人", 7L);

        verify(bindLogMapper).insert(any(MaxLabelDongleBindLogDO.class));
        verify(alertService).record(eq("A7F900000001"), eq(1L), eq(2002L),
                eq(MaxLabelDongleAlertTypeEnum.REBIND_FREQUENT), anyString());
    }

    @Test
    void updateRemark_setsRemark() {
        AdminDongleUpdateReqVO req = new AdminDongleUpdateReqVO();
        req.setId(1L);
        req.setRemark(" 测试备注 ");
        when(dongleMapper.selectById(1L)).thenReturn(dongle(1001L, null));
        service.updateRemark(req);
        verify(dongleMapper).update(isNull(), any());
    }

}
