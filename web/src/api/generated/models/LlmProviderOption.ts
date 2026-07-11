/* generated using openapi-typescript-codegen -- do not edit */
/* istanbul ignore file */
/* tslint:disable */
/* eslint-disable */
import type { LlmProtocol } from './LlmProtocol';
export type LlmProviderOption = {
    /**
     * 前端选项编码
     */
    code: string;
    /**
     * 用户可读名称
     */
    name: string;
    protocol: LlmProtocol;
    /**
     * 推荐默认 Base URL
     */
    defaultBaseUrl: string;
    /**
     * 推荐默认模型
     */
    defaultModel: string;
    /**
     * 该协议是否需要 API Key
     */
    apiKeyRequired: boolean;
    modelExamples: Array<string>;
    description: string;
};

