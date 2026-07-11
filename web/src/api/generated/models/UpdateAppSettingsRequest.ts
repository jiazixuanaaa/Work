/* generated using openapi-typescript-codegen -- do not edit */
/* istanbul ignore file */
/* tslint:disable */
/* eslint-disable */
import type { LlmProtocol } from './LlmProtocol';
export type UpdateAppSettingsRequest = {
    collectorRealEnabled?: boolean;
    collectorUserDataDir?: string;
    collectorHeadless?: boolean;
    collectorTargetLimit?: number;
    collectorPageTimeoutMs?: number;
    /**
     * 是否启用 BOSS 直聘外部 worker 采集适配器
     */
    bossExternalCollectorEnabled?: boolean;
    /**
     * BOSS 外部 worker 本地命令；启用后必须配置
     */
    bossExternalCollectorCommand?: string;
    /**
     * BOSS 外部 worker 执行超时毫秒
     */
    bossExternalCollectorTimeoutMs?: number;
    llmProtocol?: LlmProtocol;
    /**
     * 必须是带 http 或 https scheme 的合法绝对地址
     */
    llmBaseUrl?: string;
    llmModel?: string;
    /**
     * 新的 LLM API Key；留空或不传表示不修改，不会在查询接口回显
     */
    llmApiKey?: string;
    /**
     * 是否清空已保存的 LLM API Key；为 true 时优先生效
     */
    clearLlmApiKey?: boolean;
};

