package com.screencontract.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "app.wechat")
public class WeChatProperties {

    /**
     * 小程序 AppID；为空则使用本地 mock openid（仅开发联调）。
     */
    private String appId = "";

    /**
     * 小程序 AppSecret；与 appId 同时配置才会请求微信接口。
     */
    private String secret = "";

    public String getAppId() {
        return appId;
    }

    public void setAppId(String appId) {
        this.appId = appId;
    }

    public String getSecret() {
        return secret;
    }

    public void setSecret(String secret) {
        this.secret = secret;
    }

    public boolean isConfigured() {
        return appId != null && !appId.isBlank() && secret != null && !secret.isBlank();
    }
}
