package cn.iocoder.yudao.module.member.controller.admin.user;

import cn.iocoder.yudao.module.member.controller.admin.user.vo.MemberUserCreateReqVO;
import cn.iocoder.yudao.module.member.service.user.MemberUserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.prepost.PreAuthorize;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class MemberUserControllerTest {

    @Mock
    private MemberUserService memberUserService;
    @InjectMocks
    private MemberUserController controller;

    @Test
    void createUserDelegatesToServiceAndReturnsId() {
        MemberUserCreateReqVO reqVO = new MemberUserCreateReqVO();
        reqVO.setNickname("张三");
        reqVO.setMobile("13800000001");
        reqVO.setPassword("abc123");
        when(memberUserService.createUser(reqVO)).thenReturn(100L);

        assertEquals(100L, controller.createUser(reqVO).getData());
        verify(memberUserService).createUser(reqVO);
    }

    @Test
    void createUserReusesMemberUserUpdatePermission() throws Exception {
        PreAuthorize annotation = MemberUserController.class
                .getMethod("createUser", MemberUserCreateReqVO.class)
                .getAnnotation(PreAuthorize.class);
        assertEquals("@ss.hasPermission('member:user:update')", annotation.value());
    }

}
