package cn.iocoder.yudao.module.member.service.dongle;

import cn.iocoder.yudao.module.member.controller.app.dongle.vo.AppDongleReportReqVO;
import cn.iocoder.yudao.module.member.controller.app.dongle.vo.AppDongleReportRespVO;
import cn.iocoder.yudao.module.member.dal.dataobject.dongle.MaxLabelDongleDO;
import cn.iocoder.yudao.module.member.dal.mysql.dongle.MaxLabelDongleAlertMapper;
import cn.iocoder.yudao.module.member.dal.mysql.dongle.MaxLabelDongleLicenseMapper;
import cn.iocoder.yudao.module.member.dal.mysql.dongle.MaxLabelDongleMapper;
import cn.iocoder.yudao.module.member.enums.dongle.MaxLabelDongleAlertTypeEnum;
import cn.iocoder.yudao.module.member.enums.dongle.MaxLabelDongleStatusEnum;
import cn.iocoder.yudao.module.member.service.dongle.virbox.VirboxLicenseClient;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class MaxLabelDongleReportServiceImplTest {

    @Mock
    private MaxLabelDongleMapper dongleMapper;
    @Mock
    private MaxLabelDongleLicenseMapper licenseMapper;
    @Mock
    private MaxLabelDongleAlertMapper alertMapper;
    @Mock
    private MaxLabelDongleService dongleService;
    @Mock
    private MaxLabelDongleAlertService alertService;
    @Mock
    private VirboxLicenseClient virboxLicenseClient;
    @Spy
    private MaxLabelDongleProperties properties = new MaxLabelDongleProperties();
    @InjectMocks
    private MaxLabelDongleReportServiceImpl service;

    @BeforeAll
    static void initTableInfo() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, MaxLabelDongleDO.class);
    }

    private AppDongleReportReqVO req(String lockNo, boolean valid, LocalDateTime expire) {
        AppDongleReportReqVO req = new AppDongleReportReqVO();
        req.setLockNo(lockNo);
        req.setLicenseValid(valid);
        req.setLicenseExpireTime(expire);
        req.setAppVersion("1.4.7");
        return req;
    }

    private MaxLabelDongleDO dongle(long owner, int status, LocalDateTime expire) {
        return MaxLabelDongleDO.builder()
                .id(1L).lockNo("A7F900000001").ownerMemberId(owner).status(status)
                .expireTime(expire).syncStatus(1)
                .build();
    }

    @Test
    void report_unknownLockCreatesAlert() {
        AppDongleReportRespVO resp = service.report(req("a7f9 0000 0001", true, null), null);
        assertEquals("UNKNOWN", resp.getStatus());
        assertFalse(resp.getDeny());
        verify(alertService).record(eq("A7F900000001"), isNull(), isNull(),
                eq(MaxLabelDongleAlertTypeEnum.UNKNOWN_DONGLE), anyString());
    }

    @Test
    void report_disabledLockDeniesOnline() {
        LocalDateTime expire = LocalDateTime.now().plusDays(10);
        when(dongleMapper.selectByLockNo("A7F900000001"))
                .thenReturn(dongle(1001L, MaxLabelDongleStatusEnum.DISABLED.getStatus(), expire));

        AppDongleReportRespVO resp = service.report(req("A7F900000001", true, expire), null);

        assertEquals("DISABLED", resp.getStatus());
        assertTrue(resp.getDeny());
        assertEquals(expire, resp.getExpectedExpireTime());
        verify(alertService).record(eq("A7F900000001"), eq(1L), eq(1001L),
                eq(MaxLabelDongleAlertTypeEnum.DISABLED_DONGLE_USED), anyString());
    }

    @Test
    void report_expiryMismatchCreatesAlertAndRefreshRequired() {
        LocalDateTime mallExpire = LocalDateTime.now().plusDays(365);
        LocalDateTime localExpire = LocalDateTime.now().plusDays(30);
        when(dongleMapper.selectByLockNo("A7F900000001"))
                .thenReturn(dongle(1001L, MaxLabelDongleStatusEnum.NORMAL.getStatus(), mallExpire));

        AppDongleReportRespVO resp = service.report(req("A7F900000001", true, localExpire), 1001L);

        assertEquals("MISMATCH", resp.getStatus());
        assertFalse(resp.getDeny());
        assertTrue(resp.getRefreshRequired());
        assertEquals(mallExpire, resp.getExpectedExpireTime());
        verify(alertService).record(eq("A7F900000001"), eq(1L), eq(1001L),
                eq(MaxLabelDongleAlertTypeEnum.LICENSE_MISMATCH), anyString());
    }

    @Test
    void report_matchingExpiryResolvesRefreshAlert() {
        LocalDateTime expire = LocalDateTime.now().plusDays(365);
        when(dongleMapper.selectByLockNo("A7F900000001"))
                .thenReturn(dongle(1001L, MaxLabelDongleStatusEnum.NORMAL.getStatus(), expire));

        AppDongleReportRespVO resp = service.report(req("A7F900000001", true, expire), 1001L);

        assertEquals("OK", resp.getStatus());
        assertFalse(resp.getRefreshRequired());
        verify(alertService).autoResolve(eq("A7F900000001"),
                eq(MaxLabelDongleAlertTypeEnum.REFRESH_OVERDUE), anyString());
        verify(alertService, never()).record(anyString(), any(), any(),
                eq(MaxLabelDongleAlertTypeEnum.LICENSE_MISMATCH), anyString());
    }

    @Test
    void report_otherMemberCreatesMultiAccountAlert() {
        LocalDateTime expire = LocalDateTime.now().plusDays(365);
        when(dongleMapper.selectByLockNo("A7F900000001"))
                .thenReturn(dongle(1001L, MaxLabelDongleStatusEnum.NORMAL.getStatus(), expire));

        service.report(req("A7F900000001", true, expire), 2002L);

        verify(alertService).record(eq("A7F900000001"), eq(1L), eq(1001L),
                eq(MaxLabelDongleAlertTypeEnum.MULTI_ACCOUNT), anyString());
    }

}
