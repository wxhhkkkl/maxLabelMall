package cn.iocoder.yudao.module.member.service.auth.bo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 会员当前的桌面端会话（同一账号同一时间只保留一台电脑）。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MemberDesktopSessionBO {

    private Long memberId;
    private String accessToken;
    private String refreshToken;

}
