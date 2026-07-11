/* generated using openapi-typescript-codegen -- do not edit */
/* istanbul ignore file */
/* tslint:disable */
/* eslint-disable */
import type { LlmProtocol } from './LlmProtocol';
export type AppSettings = {
    /**
     * 是否启用真实平台采集
     */
    collectorRealEnabled: boolean;
    /**
     * 授权浏览器用户数据目录
     */
    collectorUserDataDir: string;
    /**
     * 采集浏览器是否无头运行
     */
    collectorHeadless: boolean;
    /**
     * 单次采集目标岗位上限
     */
    collectorTargetLimit: number;
    /**
     * 采集页面超时毫秒
     */
    collectorPageTimeoutMs: number;
    /**
     * 是否启用 BOSS 直聘外部 worker 采集适配器
     */
    bossExternalCollectorEnabled: boolean;
    /**
     * BOSS 外部 worker 本地命令；只用于本机执行，不保存平台账号密码
     */
    bossExternalCollectorCommand: string;
    /**
     * BOSS 外部 worker 执行超时毫秒
     */
    bossExternalCollectorTimeoutMs: number;
    llmProtocol: LlmProtocol;
    /**
     * LLM Base URL；OpenAI 兼容协议填写厂商 v1 地址，Ollama 填写本地服务地址
     */
    llmBaseUrl: string;
    /**
     * LLM 模型名称
     */
    llmModel: string;
    /**
     * LLM API Key 是否已配置（只读，不回显密钥）
     */
    llmApiKeyConfigured: boolean;
    /**
     * 每日采集调度 cron（只读，改动需重启）
     */
    dailyCron: string;
};

