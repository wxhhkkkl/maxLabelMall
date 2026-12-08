package cn.iocoder.yudao.module.member.service.user;

import cn.iocoder.yudao.framework.common.enums.CommonStatusEnum;
import cn.iocoder.yudao.framework.common.enums.TerminalEnum;
import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.module.member.controller.admin.user.vo.MemberUserCreateReqVO;
import cn.iocoder.yudao.module.member.dal.dataobject.user.MemberUserDO;
import cn.iocoder.yudao.module.member.dal.mysql.user.MemberUserMapper;
import cn.iocoder.yudao.module.member.mq.producer.user.MemberUserProducer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static cn.iocoder.yudao.module.member.enums.ErrorCodeConstants.USER_MOBILE_REGISTERED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
public class MemberUserServiceImplTest {

    @Mock
    private MemberUserMapper memberUserMapper;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private MemberUserProducer memberUserProducer;
    @InjectMocks
    private MemberUserServiceImpl memberUserService;

    @BeforeEach
    void setUp() {
        // 服务里注册事务同步（用户创建 MQ），单测没有事务时先初始化同步状态
        TransactionSynchronizationManager.initSynchronization();
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("127.0.0.1");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
        TransactionSynchronizationManager.clearSynchronization();
    }

    private MemberUserCreateReqVO createReqVO() {
        MemberUserCreateReqVO reqVO = new MemberUserCreateReqVO();
        reqVO.setNickname("张三");
        reqVO.setMobile("13800000001");
        reqVO.setCompany("赋签");
        reqVO.setPassword("abc123");
        return reqVO;
    }

    @Test
    void createUserStoresNicknameMobileCompanyAndEncodedPassword() {
        when(memberUserMapper.selectByMobile("13800000001")).thenReturn(null);
        when(passwordEncoder.encode("abc123")).thenReturn("encoded-abc123");

        memberUserService.createUser(createReqVO());

        ArgumentCaptor<MemberUserDO> captor = ArgumentCaptor.forClass(MemberUserDO.class);
        verify(memberUserMapper).insert(captor.capture());
        MemberUserDO user = captor.getValue();
        assertEquals("张三", user.getNickname());
        assertEquals("13800000001", user.getMobile());
        assertEquals("赋签", user.getCompany());
        assertEquals("encoded-abc123", user.getPassword());
        assertEquals(CommonStatusEnum.ENABLE.getStatus(), user.getStatus());
        assertEquals(TerminalEnum.ADMIN_AGENT.getTerminal(), user.getRegisterTerminal());
        assertEquals("127.0.0.1", user.getRegisterIp());
    }

    @Test
    void createUserRejectsMobileAlreadyRegistered() {
        when(memberUserMapper.selectByMobile("13800000001")).thenReturn(new MemberUserDO().setId(9L));

        ServiceException ex = assertThrows(ServiceException.class,
                () -> memberUserService.createUser(createReqVO()));
        assertEquals(USER_MOBILE_REGISTERED.getCode(), ex.getCode());
        verify(memberUserMapper, never()).insert(any(MemberUserDO.class));
    }

}
