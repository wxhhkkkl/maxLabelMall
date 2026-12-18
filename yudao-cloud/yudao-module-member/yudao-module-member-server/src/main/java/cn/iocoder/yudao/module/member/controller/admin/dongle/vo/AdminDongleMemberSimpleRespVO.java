package cn.iocoder.yudao.module.member.controller.admin.dongle.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Schema(description = "管理后台 - 加密狗会员选择项 Response VO")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AdminDongleMemberSimpleRespVO {

    private Long id;
    private String mobile;
    private String nickname;

}
