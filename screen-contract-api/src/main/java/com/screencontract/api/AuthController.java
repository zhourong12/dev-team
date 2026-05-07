package com.screencontract.api;

import com.screencontract.api.dto.WechatLoginRequest;
import com.screencontract.api.dto.WechatLoginResponse;
import com.screencontract.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/wechat-login")
    public WechatLoginResponse wechatLogin(@Valid @RequestBody WechatLoginRequest req) {
        return authService.wechatLogin(req.code());
    }
}
