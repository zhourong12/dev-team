package com.screencontract.api;

import com.screencontract.api.dto.MeResponse;
import com.screencontract.service.FamilyService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/me")
public class MeController {

    private final FamilyService familyService;

    public MeController(FamilyService familyService) {
        this.familyService = familyService;
    }

    @GetMapping
    public MeResponse me() {
        return familyService.me(SecurityUtils.principal().memberId());
    }
}
