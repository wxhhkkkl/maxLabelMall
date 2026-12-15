package cn.iocoder.yudao.module.member.service.org;

import cn.iocoder.yudao.framework.common.exception.ServiceException;
import cn.iocoder.yudao.framework.common.pojo.PageParam;
import cn.iocoder.yudao.framework.test.core.ut.BaseDbUnitTest;
import cn.iocoder.yudao.module.member.dal.dataobject.org.MaxLabelOrgDO;
import cn.iocoder.yudao.module.member.dal.dataobject.org.MaxLabelOrgMemberDO;
import cn.iocoder.yudao.module.member.dal.dataobject.org.MaxLabelOrgSeatDO;
import cn.iocoder.yudao.module.member.dal.dataobject.share.MaxLabelShareFolderDO;
import cn.iocoder.yudao.module.member.dal.dataobject.share.MaxLabelShareFolderMemberDO;
import cn.iocoder.yudao.module.member.dal.dataobject.user.MemberUserDO;
import cn.iocoder.yudao.module.member.dal.mysql.org.MaxLabelOrgMapper;
import cn.iocoder.yudao.module.member.dal.mysql.org.MaxLabelOrgMemberMapper;
import cn.iocoder.yudao.module.member.dal.mysql.org.MaxLabelOrgSeatMapper;
import cn.iocoder.yudao.module.member.dal.mysql.share.MaxLabelShareFolderMapper;
import cn.iocoder.yudao.module.member.dal.mysql.share.MaxLabelShareFolderMemberMapper;
import cn.iocoder.yudao.module.member.dal.mysql.user.MemberUserMapper;
import cn.iocoder.yudao.module.member.enums.org.MaxLabelOrgRoleEnum;
import jakarta.annotation.Resource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Import;

import java.time.LocalDateTime;

import static cn.iocoder.yudao.module.member.enums.ErrorCodeConstants.MEMBER_ORG_DISSOLVE_HAS_MEMBERS;
import static org.junit.jupiter.api.Assertions.*;

/**
 * 企业主体：建档同时写 OWNER 行、启停、筛选、一人一企业。
 */
@Import(MaxLabelOrgServiceImpl.class)
public class MaxLabelOrgServiceTest extends BaseDbUnitTest {

    @Resource
    private MaxLabelOrgService orgService;
    @Resource
    private MaxLabelOrgMapper orgMapper;
    @Resource
    private MaxLabelOrgMemberMapper orgMemberMapper;
    @Resource
    private MaxLabelOrgSeatMapper orgSeatMapper;
    @Resource
    private MaxLabelShareFolderMapper shareFolderMapper;
    @Resource
    private MaxLabelShareFolderMemberMapper shareFolderMemberMapper;
    @Resource
    private MemberUserMapper userMapper;

    private Long ownerId;

    @BeforeEach
    void setUp() {
        MemberUserDO owner = MemberUserDO.builder()
                .mobile("13800138020").nickname("企业主").status(0).registerIp("127.0.0.1").build();
        userMapper.insert(owner);
        ownerId = owner.getId();
    }

    private Long addUser(String mobile) {
        MemberUserDO user = MemberUserDO.builder()
                .mobile(mobile).nickname("会员" + mobile).status(0).registerIp("127.0.0.1").build();
        userMapper.insert(user);
        return user.getId();
    }

    @Test
    void createOrgWritesOwnerRow() {
        Long orgId = orgService.createOrg("测试企业", ownerId, "");

        MaxLabelOrgDO org = orgMapper.selectById(orgId);
        assertEquals(ownerId, org.getOwnerMemberId());
        MaxLabelOrgMemberDO relation = orgMemberMapper.selectByMemberId(ownerId);
        assertEquals(orgId, relation.getOrgId());
        assertEquals(MaxLabelOrgRoleEnum.OWNER.getRole(), relation.getRole());
    }

    @Test
    void disableBlocksAdminAndKeepsMemberVisible() {
        Long orgId = orgService.createOrg("测试企业", ownerId, "");
        orgService.updateStatus(orgId, 1);

        assertThrows(Exception.class, () -> orgService.requireOrgAdmin(ownerId));
        assertNotNull(orgService.getMemberOrg(ownerId));
        assertEquals(1, orgService.getMemberOrg(ownerId).getStatus());
    }

    @Test
    void pageFiltersByName() {
        orgService.createOrg("甲企业", ownerId, "");
        Long otherOwner = addUser("13800138021");
        orgService.createOrg("乙企业", otherOwner, "");

        var page = orgService.getOrgPage("甲", null, new PageParam());
        assertEquals(1L, page.getTotal());
        assertEquals("甲企业", page.getList().get(0).getName());
    }

    @Test
    void memberAlreadyInOtherOrgCannotCreateAgain() {
        orgService.createOrg("甲企业", ownerId, "");
        assertThrows(Exception.class, () -> orgService.createOrg("乙企业", ownerId, ""));
    }

    @Test
    void dissolveRejectedWhenOtherMembersExist() {
        Long orgId = orgService.createOrg("有成员的企业", ownerId, "");
        orgMemberMapper.insert(MaxLabelOrgMemberDO.builder()
                .orgId(orgId).memberId(addUser("13800138022"))
                .role(MaxLabelOrgRoleEnum.MEMBER.getRole())
                .joinedTime(LocalDateTime.now()).build());

        ServiceException exception = assertThrows(ServiceException.class,
                () -> orgService.dissolveOrg(orgId, 1L));
        assertEquals(MEMBER_ORG_DISSOLVE_HAS_MEMBERS.getCode(), exception.getCode());
        assertNotNull(orgMapper.selectById(orgId));
    }

    @Test
    void dissolveRemovesOrgAndFreesOwnerAccount() {
        Long orgId = orgService.createOrg("待解散企业", ownerId, "");
        MaxLabelOrgSeatDO seat = MaxLabelOrgSeatDO.builder()
                .orgId(orgId).memberId(ownerId).status(0)
                .operatorType(1).operatorId(ownerId).assignedTime(LocalDateTime.now()).build();
        orgSeatMapper.insert(seat);
        MaxLabelShareFolderDO folder = MaxLabelShareFolderDO.builder()
                .orgId(orgId).name("企业文件夹").creatorMemberId(ownerId).build();
        shareFolderMapper.insert(folder);
        shareFolderMemberMapper.insert(MaxLabelShareFolderMemberDO.builder()
                .folderId(folder.getId()).memberId(ownerId).build());

        orgService.dissolveOrg(orgId, 1L);

        assertNull(orgMapper.selectById(orgId));
        assertNull(orgMemberMapper.selectByMemberId(ownerId));
        assertTrue(shareFolderMemberMapper.selectMemberIdsByFolderId(folder.getId()).isEmpty());
        assertEquals(1, orgSeatMapper.selectById(seat.getId()).getStatus());
        // 成员关系是物理删除（uk_member 不含 deleted），解散后该会员可以重新建档
        assertNotNull(orgService.createOrg("新企业", ownerId, ""));
    }

    @Test
    void dissolveAllowsDisabledOrg() {
        Long orgId = orgService.createOrg("停用企业", ownerId, "");
        orgService.updateStatus(orgId, 1);

        orgService.dissolveOrg(orgId, 1L);

        assertNull(orgMapper.selectById(orgId));
    }

}
