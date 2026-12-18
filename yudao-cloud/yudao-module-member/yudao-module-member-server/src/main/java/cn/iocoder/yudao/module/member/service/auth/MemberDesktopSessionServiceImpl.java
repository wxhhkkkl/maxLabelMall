package cn.iocoder.yudao.module.member.service.auth;

import cn.hutool.core.util.StrUtil;
import cn.iocoder.yudao.framework.common.biz.system.oauth2.OAuth2TokenCommonApi;
import cn.iocoder.yudao.module.member.dal.redis.desktop.MemberDesktopSessionRedisDAO;
import cn.iocoder.yudao.module.member.service.auth.bo.MemberDesktopSessionBO;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

/**
 * 桌面端单会话实现：以会员为维度在 Redis 里保存唯一有效的桌面端令牌。
 */
@Service
public class MemberDesktopSessionServiceImpl implements MemberDesktopSessionService {

    /**
     * 与默认 OAuth2 客户端刷新令牌有效期一致（30 天）。
     */
    private static final long SESSION_TTL_SECONDS = 30L * 24 * 3600;

    @Resource
    private MemberDesktopSessionRedisDAO sessionRedisDAO;
    @Resource
    private OAuth2TokenCommonApi oauth2TokenApi;

    @Override
    public void register(Long memberId, String accessToken, String refreshToken) {
        if (memberId == null || StrUtil.isBlank(accessToken) || StrUtil.isBlank(refreshToken)) {
            return;
        }
        MemberDesktopSessionBO current = sessionRedisDAO.get(memberId);
        if (current != null && refreshToken.equals(current.getRefreshToken())) {
            if (accessToken.equals(current.getAccessToken())) {
                return;
            }
            current.setAccessToken(accessToken);
            sessionRedisDAO.save(current, SESSION_TTL_SECONDS);
            return;
        }
        if (current != null) {
            if (StrUtil.isNotBlank(current.getRefreshToken())) {
                sessionRedisDAO.markKicked(current.getRefreshToken(), SESSION_TTL_SECONDS);
            }
            if (StrUtil.isNotBlank(current.getAccessToken())) {
                oauth2TokenApi.removeAccessToken(current.getAccessToken()).getCheckedData();
            }
        }
        sessionRedisDAO.save(MemberDesktopSessionBO.builder()
                .memberId(memberId).accessToken(accessToken).refreshToken(refreshToken).build(),
                SESSION_TTL_SECONDS);
    }

    @Override
    public boolean refreshDesktopSession(Long memberId, String accessToken, String refreshToken) {
        if (memberId == null || StrUtil.isBlank(accessToken) || StrUtil.isBlank(refreshToken)) {
            return false;
        }
        MemberDesktopSessionBO current = sessionRedisDAO.get(memberId);
        if (current == null) {
            sessionRedisDAO.save(MemberDesktopSessionBO.builder()
                    .memberId(memberId).accessToken(accessToken).refreshToken(refreshToken).build(),
                    SESSION_TTL_SECONDS);
            return true;
        }
        if (refreshToken.equals(current.getRefreshToken())) {
            if (!accessToken.equals(current.getAccessToken())) {
                current.setAccessToken(accessToken);
                sessionRedisDAO.save(current, SESSION_TTL_SECONDS);
            }
            return true;
        }
        sessionRedisDAO.markKicked(refreshToken, SESSION_TTL_SECONDS);
        oauth2TokenApi.removeAccessToken(accessToken).getCheckedData();
        return false;
    }

    @Override
    public void updateAccessToken(Long memberId, String accessToken, String refreshToken) {
        if (memberId == null || StrUtil.isBlank(accessToken) || StrUtil.isBlank(refreshToken)) {
            return;
        }
        MemberDesktopSessionBO current = sessionRedisDAO.get(memberId);
        if (current == null || !refreshToken.equals(current.getRefreshToken())
                || accessToken.equals(current.getAccessToken())) {
            return;
        }
        current.setAccessToken(accessToken);
        sessionRedisDAO.save(current, SESSION_TTL_SECONDS);
    }

    @Override
    public boolean isKicked(String refreshToken) {
        return StrUtil.isNotBlank(refreshToken) && sessionRedisDAO.isKicked(refreshToken);
    }

    @Override
    public void clearIfMatches(Long memberId, String refreshToken) {
        if (memberId == null || StrUtil.isBlank(refreshToken)) {
            return;
        }
        MemberDesktopSessionBO current = sessionRedisDAO.get(memberId);
        if (current != null && refreshToken.equals(current.getRefreshToken())) {
            sessionRedisDAO.delete(memberId);
        }
    }

}
