package cn.iocoder.yudao.module.member.service.auth;

import cn.iocoder.yudao.framework.common.biz.system.oauth2.OAuth2TokenCommonApi;
import cn.iocoder.yudao.framework.common.biz.system.oauth2.dto.OAuth2AccessTokenRespDTO;
import cn.iocoder.yudao.module.member.dal.redis.desktop.MemberDesktopSessionRedisDAO;
import cn.iocoder.yudao.module.member.service.auth.bo.MemberDesktopSessionBO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MemberDesktopSessionServiceImplTest {

    private static final long TTL_SECONDS = 30L * 24 * 3600;

    @Mock
    private MemberDesktopSessionRedisDAO sessionRedisDAO;
    @Mock
    private OAuth2TokenCommonApi oauth2TokenApi;
    @InjectMocks
    private MemberDesktopSessionServiceImpl service;

    @Test
    void registerFirstSession_savesWithoutKicking() {
        when(sessionRedisDAO.get(42L)).thenReturn(null);

        service.register(42L, "at-1", "rt-1");

        ArgumentCaptor<MemberDesktopSessionBO> captor = ArgumentCaptor.forClass(MemberDesktopSessionBO.class);
        verify(sessionRedisDAO).save(captor.capture(), org.mockito.ArgumentMatchers.eq(TTL_SECONDS));
        assertEquals(42L, captor.getValue().getMemberId());
        assertEquals("at-1", captor.getValue().getAccessToken());
        assertEquals("rt-1", captor.getValue().getRefreshToken());
        verify(sessionRedisDAO, never()).markKicked(anyString(), anyLong());
        verify(oauth2TokenApi, never()).removeAccessToken(anyString());
    }

    @Test
    void registerNewSession_kicksPreviousDesktopSession() {
        when(sessionRedisDAO.get(42L)).thenReturn(new MemberDesktopSessionBO(42L, "at-old", "rt-old"));
        when(oauth2TokenApi.removeAccessToken("at-old")).thenReturn(success(new OAuth2AccessTokenRespDTO()));

        service.register(42L, "at-new", "rt-new");

        verify(sessionRedisDAO).markKicked("rt-old", TTL_SECONDS);
        verify(oauth2TokenApi).removeAccessToken("at-old");
        ArgumentCaptor<MemberDesktopSessionBO> captor = ArgumentCaptor.forClass(MemberDesktopSessionBO.class);
        verify(sessionRedisDAO).save(captor.capture(), org.mockito.ArgumentMatchers.eq(TTL_SECONDS));
        assertEquals(42L, captor.getValue().getMemberId());
        assertEquals("at-new", captor.getValue().getAccessToken());
        assertEquals("rt-new", captor.getValue().getRefreshToken());
    }

    @Test
    void registerSameRefreshToken_updatesAccessTokenWithoutKicking() {
        when(sessionRedisDAO.get(42L)).thenReturn(new MemberDesktopSessionBO(42L, "at-old", "rt-1"));

        service.register(42L, "at-2", "rt-1");

        verify(sessionRedisDAO, never()).markKicked(anyString(), anyLong());
        verify(oauth2TokenApi, never()).removeAccessToken(anyString());
        ArgumentCaptor<MemberDesktopSessionBO> captor = ArgumentCaptor.forClass(MemberDesktopSessionBO.class);
        verify(sessionRedisDAO).save(captor.capture(), org.mockito.ArgumentMatchers.eq(TTL_SECONDS));
        assertEquals("at-2", captor.getValue().getAccessToken());
        assertEquals("rt-1", captor.getValue().getRefreshToken());
    }

    @Test
    void registerSameRefreshTokenAndAccessToken_isNoop() {
        when(sessionRedisDAO.get(42L)).thenReturn(new MemberDesktopSessionBO(42L, "at-1", "rt-1"));

        service.register(42L, "at-1", "rt-1");

        verify(sessionRedisDAO, never()).save(org.mockito.ArgumentMatchers.any(), anyLong());
        verify(sessionRedisDAO, never()).markKicked(anyString(), anyLong());
    }

    @Test
    void refreshDesktopSession_firstLegacyRefresh_registersSession() {
        when(sessionRedisDAO.get(42L)).thenReturn(null);

        assertEquals(true, service.refreshDesktopSession(42L, "at-2", "rt-1"));

        ArgumentCaptor<MemberDesktopSessionBO> captor = ArgumentCaptor.forClass(MemberDesktopSessionBO.class);
        verify(sessionRedisDAO).save(captor.capture(), org.mockito.ArgumentMatchers.eq(TTL_SECONDS));
        assertEquals("at-2", captor.getValue().getAccessToken());
        assertEquals("rt-1", captor.getValue().getRefreshToken());
    }

    @Test
    void refreshDesktopSession_staleDesktopToken_isRejectedAndRevoked() {
        when(sessionRedisDAO.get(42L)).thenReturn(new MemberDesktopSessionBO(42L, "at-newer", "rt-newer"));
        when(oauth2TokenApi.removeAccessToken("at-stale-refreshed"))
                .thenReturn(success(new OAuth2AccessTokenRespDTO()));

        assertEquals(false, service.refreshDesktopSession(42L, "at-stale-refreshed", "rt-stale"));

        verify(sessionRedisDAO).markKicked("rt-stale", TTL_SECONDS);
        verify(oauth2TokenApi).removeAccessToken("at-stale-refreshed");
        verify(sessionRedisDAO, never()).save(org.mockito.ArgumentMatchers.any(), anyLong());
    }

    @Test
    void refreshDesktopSession_matchingSession_updatesAccessToken() {
        when(sessionRedisDAO.get(42L)).thenReturn(new MemberDesktopSessionBO(42L, "at-1", "rt-1"));

        assertEquals(true, service.refreshDesktopSession(42L, "at-2", "rt-1"));

        ArgumentCaptor<MemberDesktopSessionBO> captor = ArgumentCaptor.forClass(MemberDesktopSessionBO.class);
        verify(sessionRedisDAO).save(captor.capture(), org.mockito.ArgumentMatchers.eq(TTL_SECONDS));
        assertEquals("at-2", captor.getValue().getAccessToken());
        assertEquals("rt-1", captor.getValue().getRefreshToken());
    }

    @Test
    void updateAccessToken_onlyTouchesMatchingDesktopSession() {
        when(sessionRedisDAO.get(42L)).thenReturn(new MemberDesktopSessionBO(42L, "at-old", "rt-1"));

        service.updateAccessToken(42L, "at-2", "rt-other");

        verify(sessionRedisDAO, never()).save(org.mockito.ArgumentMatchers.any(), anyLong());

        service.updateAccessToken(42L, "at-2", "rt-1");

        ArgumentCaptor<MemberDesktopSessionBO> captor = ArgumentCaptor.forClass(MemberDesktopSessionBO.class);
        verify(sessionRedisDAO).save(captor.capture(), org.mockito.ArgumentMatchers.eq(TTL_SECONDS));
        assertEquals("at-2", captor.getValue().getAccessToken());
    }

    @Test
    void isKicked_delegatesToRedisMarker() {
        when(sessionRedisDAO.isKicked("rt-1")).thenReturn(true);

        assertEquals(true, service.isKicked("rt-1"));
        assertEquals(false, service.isKicked(""));
    }

    @Test
    void clearIfMatches_deletesOnlyTheCurrentDesktopSession() {
        when(sessionRedisDAO.get(42L)).thenReturn(new MemberDesktopSessionBO(42L, "at-1", "rt-1"));

        service.clearIfMatches(42L, "rt-other");

        verify(sessionRedisDAO, never()).delete(anyLong());

        service.clearIfMatches(42L, "rt-1");

        verify(sessionRedisDAO).delete(42L);
    }

}
