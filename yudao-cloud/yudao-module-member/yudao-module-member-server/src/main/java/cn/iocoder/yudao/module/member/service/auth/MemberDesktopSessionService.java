package cn.iocoder.yudao.module.member.service.auth;

/**
 * 桌面端单会话（同一账号同一时间只能一台电脑登录）。
 */
public interface MemberDesktopSessionService {

    /**
     * 登记一次桌面端登录；若该会员已有其他桌面端会话，先注销旧会话并记录“被顶掉”标记。
     */
    void register(Long memberId, String accessToken, String refreshToken);

    /**
     * 处理桌面端刷新令牌。
     * <ul>
     *     <li>尚无会话记录（历史会话）：登记为当前桌面端会话</li>
     *     <li>刷新令牌与当前会话一致：同步新的访问令牌</li>
     *     <li>属于已被顶掉的旧会话：撤销刚签发的访问令牌并标记被顶，返回 false</li>
     * </ul>
     */
    boolean refreshDesktopSession(Long memberId, String accessToken, String refreshToken);

    /**
     * 非桌面端请求刷新了某个桌面端会话的访问令牌时，同步更新当前会话记录（不改动归属）。
     */
    void updateAccessToken(Long memberId, String accessToken, String refreshToken);

    /**
     * 该刷新令牌是否是因为被另一台电脑顶掉而失效。
     */
    boolean isKicked(String refreshToken);

    /**
     * 退出登录时清理匹配的桌面端会话记录。
     */
    void clearIfMatches(Long memberId, String refreshToken);

}
