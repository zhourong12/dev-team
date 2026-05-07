package com.screencontract.wechat;

import com.screencontract.api.ApiException;
import com.screencontract.config.WeChatProperties;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

@Service
public class WeChatOAuthService {

    private static final String CODE2SESSION =
            "https://api.weixin.qq.com/sns/jscode2session";

    private final WeChatProperties props;
    private final RestTemplate restTemplate;

    public WeChatOAuthService(WeChatProperties props, RestTemplate restTemplate) {
        this.props = props;
        this.restTemplate = restTemplate;
    }

    /**
     * 用小程序 wx.login 返回的 code 换取 openid。
     * 未配置 appId/secret 时走本地 mock，便于无资质环境开发。
     */
    public String codeToOpenid(String jsCode) {
        if (jsCode == null || jsCode.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "jsCode 不能为空");
        }
        if (!props.isConfigured()) {
            return mockOpenid(jsCode);
        }
        String url = UriComponentsBuilder.fromUriString(CODE2SESSION)
                .queryParam("appid", props.getAppId())
                .queryParam("secret", props.getSecret())
                .queryParam("js_code", jsCode)
                .queryParam("grant_type", "authorization_code")
                .build(true)
                .toUriString();
        WeChatCode2SessionResponse body = restTemplate.getForObject(url, WeChatCode2SessionResponse.class);
        if (body == null) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "微信接口无响应");
        }
        if (body.getErrcode() != null && body.getErrcode() != 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "微信登录失败: " + body.getErrmsg());
        }
        if (body.getOpenid() == null || body.getOpenid().isBlank()) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "微信未返回 openid");
        }
        return body.getOpenid();
    }

    private static String mockOpenid(String jsCode) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(jsCode.getBytes(StandardCharsets.UTF_8));
            return "MOCK_" + HexFormat.of().formatHex(digest, 0, 12);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
