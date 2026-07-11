package com.example.boss.domain;

import com.example.boss.enums.FailureType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Unit tests for platform access block detection rules.
 */
class PlatformAccessBlockDetectorTests {

    /**
     * Verifies captcha and security verification content stops collection for manual action.
     */
    @Test
    void detectsCaptchaAndSecurityVerification() {
        PlatformAccessBlock captcha = PlatformAccessBlockDetector.detect("请完成 CAPTCHA 验证后继续");
        PlatformAccessBlock security = PlatformAccessBlockDetector.detect("平台安全验证中，请稍后");
        PlatformAccessBlock humanCheck = PlatformAccessBlockDetector.detect("需要完成人机验证");

        assertThat(captcha.blocked()).isTrue();
        assertThat(captcha.failureType()).isEqualTo(FailureType.CAPTCHA_REQUIRED);
        assertThat(security.failureType()).isEqualTo(FailureType.CAPTCHA_REQUIRED);
        assertThat(humanCheck.failureType()).isEqualTo(FailureType.CAPTCHA_REQUIRED);
    }

    /**
     * Verifies access-limit content stops collection as an access control failure.
     */
    @Test
    void detectsAccessLimitedPages() {
        PlatformAccessBlock tooFrequent = PlatformAccessBlockDetector.detect("访问过于频繁，请稍后再试");
        PlatformAccessBlock forbidden = PlatformAccessBlockDetector.detect("403 Forbidden Access Denied");
        PlatformAccessBlock riskControl = PlatformAccessBlockDetector.detect("请求过于频繁，触发风控");

        assertThat(tooFrequent.blocked()).isTrue();
        assertThat(tooFrequent.failureType()).isEqualTo(FailureType.ACCESS_LIMITED);
        assertThat(forbidden.failureType()).isEqualTo(FailureType.ACCESS_LIMITED);
        assertThat(riskControl.failureType()).isEqualTo(FailureType.ACCESS_LIMITED);
    }

    /**
     * Verifies login content stops collection for manual login confirmation.
     */
    @Test
    void detectsLoginRequiredPages() {
        PlatformAccessBlock chineseLogin = PlatformAccessBlockDetector.detect("请登录后查看岗位");
        PlatformAccessBlock englishLogin = PlatformAccessBlockDetector.detect("Please sign in to continue");
        PlatformAccessBlock missingSession = PlatformAccessBlockDetector.detect("当前未登录");

        assertThat(chineseLogin.blocked()).isTrue();
        assertThat(chineseLogin.failureType()).isEqualTo(FailureType.LOGIN_REQUIRED);
        assertThat(englishLogin.failureType()).isEqualTo(FailureType.LOGIN_REQUIRED);
        assertThat(missingSession.failureType()).isEqualTo(FailureType.LOGIN_REQUIRED);
    }

    /**
     * Verifies captcha and access limits take priority over generic login text.
     */
    @Test
    void securityAndAccessLimitsTakePriorityOverLoginText() {
        PlatformAccessBlock captchaWithLogin = PlatformAccessBlockDetector.detect("登录状态异常，请完成验证码");
        PlatformAccessBlock accessLimitedWithLogin = PlatformAccessBlockDetector.detect("登录成功但访问受限");

        assertThat(captchaWithLogin.failureType()).isEqualTo(FailureType.CAPTCHA_REQUIRED);
        assertThat(accessLimitedWithLogin.failureType()).isEqualTo(FailureType.ACCESS_LIMITED);
    }

    /**
     * Verifies normal pages remain allowed.
     */
    @Test
    void allowsNormalJobListPages() {
        PlatformAccessBlock result = PlatformAccessBlockDetector.detect("<html><body><div class='job-card'>Java 后端</div></body></html>");

        assertThat(result.blocked()).isFalse();
        assertThat(result.failureType()).isNull();
        assertThat(result.message()).isEmpty();
    }

    /**
     * Verifies empty page content is treated as not blocked.
     */
    @Test
    void emptyContentIsNotAccessBlocked() {
        assertThat(PlatformAccessBlockDetector.detect(null).blocked()).isFalse();
        assertThat(PlatformAccessBlockDetector.detect("").blocked()).isFalse();
    }
}
