package cn.iocoder.yudao.module.member.controller.admin.dongle.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Schema(description = "管理后台 - 加密狗操作结果 Response VO")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminDongleOperationRespVO {

    private Long id;
    private LocalDateTime expireTime;
    private Integer syncStatus;
    private String syncError;
    private LocalDateTime syncTime;

}
