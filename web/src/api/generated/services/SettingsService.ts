/* generated using openapi-typescript-codegen -- do not edit */
/* istanbul ignore file */
/* tslint:disable */
/* eslint-disable */
import type { AppSettingsResponseWrapper } from '../models/AppSettingsResponseWrapper';
import type { LlmTestResponseWrapper } from '../models/LlmTestResponseWrapper';
import type { SettingsOptionsResponseWrapper } from '../models/SettingsOptionsResponseWrapper';
import type { UpdateAppSettingsRequest } from '../models/UpdateAppSettingsRequest';
import type { CancelablePromise } from '../core/CancelablePromise';
import { OpenAPI } from '../core/OpenAPI';
import { request as __request } from '../core/request';
export class SettingsService {
    /**
     * 查询运行时系统配置
     * @returns AppSettingsResponseWrapper 当前运行时配置
     * @throws ApiError
     */
    public static getSettings(): CancelablePromise<AppSettingsResponseWrapper> {
        return __request(OpenAPI, {
            method: 'GET',
            url: '/api/settings',
        });
    }
    /**
     * 更新运行时系统配置
     * @returns AppSettingsResponseWrapper 更新后的运行时配置
     * @throws ApiError
     */
    public static updateSettings({
        requestBody,
    }: {
        requestBody: UpdateAppSettingsRequest,
    }): CancelablePromise<AppSettingsResponseWrapper> {
        return __request(OpenAPI, {
            method: 'PUT',
            url: '/api/settings',
            body: requestBody,
            mediaType: 'application/json',
        });
    }
    /**
     * 查询系统设置可选项
     * @returns SettingsOptionsResponseWrapper 系统设置可选项
     * @throws ApiError
     */
    public static getSettingsOptions(): CancelablePromise<SettingsOptionsResponseWrapper> {
        return __request(OpenAPI, {
            method: 'GET',
            url: '/api/settings/options',
        });
    }
    /**
     * 测试当前 LLM 配置
     * @returns LlmTestResponseWrapper LLM 配置测试结果
     * @throws ApiError
     */
    public static testLlmSettings(): CancelablePromise<LlmTestResponseWrapper> {
        return __request(OpenAPI, {
            method: 'POST',
            url: '/api/settings/llm/test',
        });
    }
}
