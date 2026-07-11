package com.example.boss.collector.impl;

import com.example.boss.collector.JobPlatformCollector;
import com.example.boss.domain.CollectionContext;
import com.example.boss.domain.CollectionResult;
import com.example.boss.enums.FailureType;

/**
 * Base collector for platforms that currently require manual authorized access before automated collection.
 */
public abstract class ManualLoginRequiredCollectorSupport implements JobPlatformCollector {

    private final String platformCode;

    private final String platformName;

    /**
     * Creates the manual-access collector support.
     *
     * @param platformCode platform code
     * @param platformName platform display name
     */
    protected ManualLoginRequiredCollectorSupport(String platformCode, String platformName) {
        this.platformCode = platformCode;
        this.platformName = platformName;
    }

    @Override
    public String platformCode() {
        return platformCode;
    }

    @Override
    public CollectionResult collect(CollectionContext context) {
        return waitingManual(context, FailureType.LOGIN_REQUIRED, platformName + " 当前需要人工确认登录态、验证码或访问限制后再继续采集");
    }

    /**
     * Builds a manual handling result for this platform.
     *
     * @param context collection context
     * @param failureType failure type
     * @param message failure message
     * @return waiting manual collection result
     */
    protected CollectionResult waitingManual(CollectionContext context, FailureType failureType, String message) {
        return CollectionResult.waitingManual(failureType, message, manualActionHint(context));
    }

    /**
     * Builds the stable manual recovery instruction used by waiting and partial collection results.
     *
     * @param context collection context
     * @return manual recovery instruction
     */
    protected String manualActionHint(CollectionContext context) {
        return "请在合规前提下完成 " + platformName + " 的登录态或验证码处理后重试；"
                + "系统不会绕过平台风控，不会绕过平台登录或验证码，不会保存账号密码。"
                + "搜索关键词：" + context.getKeyword() + "，目标数量：" + context.getTargetLimit() + "。";
    }

    /**
     * Returns the platform display name.
     *
     * @return platform display name
     */
    protected String platformName() {
        return platformName;
    }
}
