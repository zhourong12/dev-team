package com.screencontract.service;

import com.screencontract.api.ApiException;
import com.screencontract.api.dto.*;
import com.screencontract.domain.*;
import com.screencontract.repo.ContractChangeLogRepository;
import com.screencontract.repo.FamilyContractRepository;
import com.screencontract.repo.FamilyRepository;
import com.screencontract.repo.MemberRepository;
import com.screencontract.security.JwtService;
import com.screencontract.wechat.WeChatOAuthService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;

@Service
public class FamilyService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final FamilyRepository familyRepository;
    private final MemberRepository memberRepository;
    private final FamilyContractRepository contractRepository;
    private final ContractChangeLogRepository contractChangeLogRepository;
    private final JwtService jwtService;
    private final WeChatOAuthService weChatOAuthService;

    public FamilyService(
            FamilyRepository familyRepository,
            MemberRepository memberRepository,
            FamilyContractRepository contractRepository,
            ContractChangeLogRepository contractChangeLogRepository,
            JwtService jwtService,
            WeChatOAuthService weChatOAuthService) {
        this.familyRepository = familyRepository;
        this.memberRepository = memberRepository;
        this.contractRepository = contractRepository;
        this.contractChangeLogRepository = contractChangeLogRepository;
        this.jwtService = jwtService;
        this.weChatOAuthService = weChatOAuthService;
    }

    @Transactional
    public CreateFamilyResponse createFamily(CreateFamilyRequest req) {
        String openid = weChatOAuthService.codeToOpenid(req.jsCode());
        memberRepository
                .findByOpenid(openid)
                .ifPresent(
                        m -> {
                            throw new ApiException(
                                    HttpStatus.CONFLICT, "当前微信已绑定账号，请返回首页使用自动登录");
                        });

        String code;
        int guard = 0;
        do {
            code = String.format("%06d", RANDOM.nextInt(1_000_000));
            guard++;
            if (guard > 50) {
                throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "无法生成家庭码");
            }
        } while (familyRepository.findByJoinCode(code).isPresent());

        Family f = new Family();
        f.setJoinCode(code);
        f = familyRepository.save(f);

        Member parent = new Member();
        parent.setFamily(f);
        parent.setRole(MemberRole.PARENT);
        parent.setNickname(req.parentNickname().trim());
        parent.setOpenid(openid);
        parent = memberRepository.save(parent);

        FamilyContract c = new FamilyContract();
        c.setFamily(f);
        c.setDailyLimitMinutes(60);
        c.setStickerThemeId(1);
        contractRepository.save(c);

        appendContractLog(f, parent, 60, 1, "创建家庭·初始契约");

        String token = jwtService.createToken(parent.getId(), f.getId(), MemberRole.PARENT);
        return new CreateFamilyResponse(f.getId(), f.getJoinCode(), token);
    }

    @Transactional
    public JoinFamilyResponse join(JoinFamilyRequest req) {
        String openid = weChatOAuthService.codeToOpenid(req.jsCode());
        memberRepository
                .findByOpenid(openid)
                .ifPresent(
                        m -> {
                            throw new ApiException(
                                    HttpStatus.CONFLICT, "当前微信已绑定账号，请返回首页使用自动登录");
                        });

        Family f = familyRepository.findByJoinCode(req.joinCode())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "家庭码不存在"));

        Member child = new Member();
        child.setFamily(f);
        child.setRole(MemberRole.CHILD);
        child.setNickname(req.childNickname().trim());
        child.setOpenid(openid);
        child = memberRepository.save(child);

        String token = jwtService.createToken(child.getId(), f.getId(), MemberRole.CHILD);
        return new JoinFamilyResponse(f.getId(), child.getId(), token);
    }

    @Transactional(readOnly = true)
    public MeResponse me(long memberId) {
        Member m = memberRepository.findById(memberId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "用户不存在"));
        String joinCode = m.getFamily().getJoinCode();
        return new MeResponse(
                m.getId(),
                m.getFamily().getId(),
                m.getRole().name(),
                m.getNickname(),
                m.getRole() == MemberRole.PARENT ? joinCode : null);
    }

    @Transactional(readOnly = true)
    public ContractResponse getContract(long familyId, long requestMemberId) {
        assertMemberOfFamily(requestMemberId, familyId);
        FamilyContract c = contractRepository.findByFamily_Id(familyId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "契约不存在"));
        return new ContractResponse(c.getDailyLimitMinutes(), c.getStickerThemeId());
    }

    @Transactional
    public ContractResponse updateContract(long familyId, long parentMemberId, UpdateContractRequest req) {
        Member m = memberRepository.findById(parentMemberId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "用户不存在"));
        if (m.getRole() != MemberRole.PARENT || !m.getFamily().getId().equals(familyId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "仅家长可修改契约");
        }
        FamilyContract c = contractRepository.findByFamily_Id(familyId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "契约不存在"));
        c.setDailyLimitMinutes(req.dailyLimitMinutes());
        c.setStickerThemeId(req.stickerThemeId());
        contractRepository.save(c);
        appendContractLog(m.getFamily(), m, req.dailyLimitMinutes(), req.stickerThemeId(), "家长修改契约");
        return new ContractResponse(c.getDailyLimitMinutes(), c.getStickerThemeId());
    }

    private void appendContractLog(Family family, Member changedBy, int limitMin, int stickerId, String reason) {
        ContractChangeLog log = new ContractChangeLog();
        log.setFamily(family);
        log.setChangedBy(changedBy);
        log.setDailyLimitMinutes(limitMin);
        log.setStickerThemeId(stickerId);
        log.setReason(reason);
        contractChangeLogRepository.save(log);
    }

    private void assertMemberOfFamily(long memberId, long familyId) {
        Member m = memberRepository.findById(memberId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "用户不存在"));
        if (!m.getFamily().getId().equals(familyId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "不在该家庭");
        }
    }
}
