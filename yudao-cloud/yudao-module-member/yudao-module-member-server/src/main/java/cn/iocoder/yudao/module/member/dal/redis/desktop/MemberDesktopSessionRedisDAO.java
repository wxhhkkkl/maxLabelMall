package cn.iocoder.yudao.module.member.dal.redis.desktop;

import cn.iocoder.yudao.framework.common.util.json.JsonUtils;
import cn.iocoder.yudao.module.member.service.auth.bo.MemberDesktopSessionBO;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Repository;

import jakarta.annotation.Resource;
import java.util.concurrent.TimeUnit;

import static cn.iocoder.yudao.module.member.dal.redis.RedisKeyConstants.MEMBER_DESKTOP_SESSION;
import static cn.iocoder.yudao.module.member.dal.redis.RedisKeyConstants.MEMBER_DESKTOP_SESSION_KICKED;

/**
 * 桌面端单会话相关的 Redis 存取。
 */
@Repository
public class MemberDesktopSessionRedisDAO {

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    public MemberDesktopSessionBO get(Long memberId) {
        return JsonUtils.parseObject(
                stringRedisTemplate.opsForValue().get(formatSessionKey(memberId)),
                MemberDesktopSessionBO.class);
    }

    public void save(MemberDesktopSessionBO session, long ttlSeconds) {
        stringRedisTemplate.opsForValue().set(formatSessionKey(session.getMemberId()),
                JsonUtils.toJsonString(session), ttlSeconds, TimeUnit.SECONDS);
    }

    public void delete(Long memberId) {
        stringRedisTemplate.delete(formatSessionKey(memberId));
    }

    public void markKicked(String refreshToken, long ttlSeconds) {
        stringRedisTemplate.opsForValue().set(formatKickedKey(refreshToken), "1", ttlSeconds, TimeUnit.SECONDS);
    }

    public boolean isKicked(String refreshToken) {
        return stringRedisTemplate.opsForValue().get(formatKickedKey(refreshToken)) != null;
    }

    private static String formatSessionKey(Long memberId) {
        return String.format(MEMBER_DESKTOP_SESSION, memberId);
    }

    private static String formatKickedKey(String refreshToken) {
        return String.format(MEMBER_DESKTOP_SESSION_KICKED, refreshToken);
    }

}
