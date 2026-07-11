package com.example.boss.domain;

import com.example.boss.enums.FailureType;
import java.util.Locale;

/**
 * Detects login, captcha, and access-control pages that must stop automated collection.
 */
public final class PlatformAccessBlockDetector {

    /**
     * Prevents instantiation.
     */
    private PlatformAccessBlockDetector() {
    }

    /**
     * Detects whether a platform page requires manual intervention.
     *
     * @param pageContent raw page HTML or visible content
     * @return access block result
     */
    public static PlatformAccessBlock detect(String pageContent) {
        String content = pageContent == null ? "" : pageContent.toLowerCase(Locale.ROOT);
        if (content.contains("验证码")
                || content.contains("captcha")
                || content.contains("安全验证")
                || content.contains("人机验证")) {
            return PlatformAccessBlock.blocked(FailureType.CAPTCHA_REQUIRED, "需要人工完成验证码或安全验证");
        }
        if (content.contains("访问过于频繁")
                || content.contains("风控")
                || content.contains("403")
                || content.contains("forbidden")
                || content.contains("access denied")
                || content.contains("访问受限")
                || content.contains("请求过于频繁")) {
            return PlatformAccessBlock.blocked(FailureType.ACCESS_LIMITED, "访问受限或触发平台风控");
        }
        if (content.contains("登录")
                || content.contains("login")
                || content.contains("sign in")
                || content.contains("请先登入")
                || content.contains("未登录")) {
            return PlatformAccessBlock.blocked(FailureType.LOGIN_REQUIRED, "需要人工确认授权登录态");
        }
        return PlatformAccessBlock.allowed();
    }
}
