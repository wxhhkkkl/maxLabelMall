package cn.iocoder.yudao.module.member.controller.admin.orgcert;

import cn.iocoder.yudao.framework.common.pojo.CommonResult;
import cn.iocoder.yudao.framework.common.pojo.PageResult;
import cn.iocoder.yudao.framework.common.util.object.BeanUtils;
import cn.iocoder.yudao.framework.security.core.util.SecurityFrameworkUtils;
import cn.iocoder.yudao.module.member.controller.admin.orgcert.vo.AdminMemberOrgCertPageReqVO;
import cn.iocoder.yudao.module.member.controller.admin.orgcert.vo.AdminMemberOrgCertRespVO;
import cn.iocoder.yudao.module.member.controller.admin.orgcert.vo.AdminMemberOrgCertReviewReqVO;
import cn.iocoder.yudao.module.member.dal.dataobject.org.MaxLabelOrgCertDO;
import cn.iocoder.yudao.module.member.dal.dataobject.user.MemberUserDO;
import cn.iocoder.yudao.module.member.dal.mysql.user.MemberUserMapper;
import cn.iocoder.yudao.module.member.service.org.MaxLabelOrgCertService;
import cn.iocoder.yudao.module.system.api.user.AdminUserApi;
import cn.iocoder.yudao.module.system.api.user.dto.AdminUserRespDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.Set;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.framework.common.pojo.CommonResult.success;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertMap;
import static cn.iocoder.yudao.framework.common.util.collection.CollectionUtils.convertSet;
import static cn.iocoder.yudao.module.member.enums.ErrorCodeConstants.MEMBER_ORG_CERT_NOT_FOUND;

@Tag(name = "管理后台 - MaxLabel 企业认证")
@RestController
@RequestMapping("/member/org/certification")
@Validated
public class AdminMemberOrgCertController {

    @Resource
    private MaxLabelOrgCertService certService;
    @Resource
    private MemberUserMapper memberUserMapper;
    @Resource
    private AdminUserApi adminUserApi;

    @GetMapping("/page")
    @Operation(summary = "企业认证申请分页")
    @PreAuthorize("@ss.hasPermission('member:org-cert:query')")
    public CommonResult<PageResult<AdminMemberOrgCertRespVO>> getPage(@Valid AdminMemberOrgCertPageReqVO reqVO) {
        PageResult<MaxLabelOrgCertDO> page = certService.getPage(reqVO.getKeyword(), reqVO.getStatus(), reqVO);
        Map<Long, MemberUserDO> memberMap = getMemberMap(page);
        Map<Long, AdminUserRespDTO> reviewerMap = getReviewerMap(page);
        return success(new PageResult<>(page.getList().stream()
                .map(cert -> toRespVO(cert, memberMap, reviewerMap)).toList(), page.getTotal()));
    }

    @GetMapping("/get")
    @Operation(summary = "企业认证申请详情")
    @Parameter(name = "id", description = "申请编号", required = true)
    @PreAuthorize("@ss.hasPermission('member:org-cert:query')")
    public CommonResult<AdminMemberOrgCertRespVO> get(@RequestParam("id") Long id) {
        MaxLabelOrgCertDO cert = certService.getCert(id);
        if (cert == null) {
            throw exception(MEMBER_ORG_CERT_NOT_FOUND);
        }
        PageResult<MaxLabelOrgCertDO> single = new PageResult<>();
        single.setList(java.util.List.of(cert));
        single.setTotal(1L);
        return success(toRespVO(cert, getMemberMap(single), getReviewerMap(single)));
    }

    @PostMapping("/approve")
    @Operation(summary = "审核通过：新建企业并设申请人为 OWNER")
    @PreAuthorize("@ss.hasPermission('member:org-cert:review')")
    public CommonResult<Long> approve(@Valid @RequestBody AdminMemberOrgCertReviewReqVO reqVO) {
        return success(certService.approve(reqVO.getId(), SecurityFrameworkUtils.getLoginUserId()));
    }

    @PostMapping("/reject")
    @Operation(summary = "审核驳回（原因必填）")
    @PreAuthorize("@ss.hasPermission('member:org-cert:review')")
    public CommonResult<Boolean> reject(@Valid @RequestBody AdminMemberOrgCertReviewReqVO reqVO) {
        certService.reject(reqVO.getId(), SecurityFrameworkUtils.getLoginUserId(), reqVO.getReason());
        return success(true);
    }

    private Map<Long, MemberUserDO> getMemberMap(PageResult<MaxLabelOrgCertDO> page) {
        Set<Long> memberIds = convertSet(page.getList(), MaxLabelOrgCertDO::getMemberId);
        if (memberIds.isEmpty()) {
            return Map.of();
        }
        return convertMap(memberUserMapper.selectBatchIds(memberIds), MemberUserDO::getId);
    }

    private Map<Long, AdminUserRespDTO> getReviewerMap(PageResult<MaxLabelOrgCertDO> page) {
        Set<Long> reviewerIds = convertSet(page.getList(), MaxLabelOrgCertDO::getReviewerId,
                cert -> cert.getReviewerId() != null);
        if (reviewerIds.isEmpty()) {
            return Map.of();
        }
        return convertMap(adminUserApi.getUserList(reviewerIds).getCheckedData(), AdminUserRespDTO::getId);
    }

    private AdminMemberOrgCertRespVO toRespVO(MaxLabelOrgCertDO cert, Map<Long, MemberUserDO> memberMap,
                                              Map<Long, AdminUserRespDTO> reviewerMap) {
        AdminMemberOrgCertRespVO respVO = BeanUtils.toBean(cert, AdminMemberOrgCertRespVO.class);
        MemberUserDO member = memberMap.get(cert.getMemberId());
        if (member != null) {
            respVO.setMemberNickname(member.getNickname());
            respVO.setMemberMobile(maskMobile(member.getMobile()));
        }
        if (cert.getReviewerId() != null) {
            AdminUserRespDTO reviewer = reviewerMap.get(cert.getReviewerId());
            if (reviewer != null) {
                respVO.setReviewerNickname(reviewer.getNickname());
            }
        }
        return respVO;
    }

    private static String maskMobile(String mobile) {
        if (mobile == null || mobile.length() < 7) {
            return mobile;
        }
        return mobile.substring(0, 3) + "****" + mobile.substring(mobile.length() - 4);
    }

}
