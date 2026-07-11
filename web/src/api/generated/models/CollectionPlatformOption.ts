/* generated using openapi-typescript-codegen -- do not edit */
/* istanbul ignore file */
/* tslint:disable */
/* eslint-disable */
import type { CollectionMode } from './CollectionMode';
export type CollectionPlatformOption = {
    code: string;
    name: string;
    supportedModes: Array<CollectionMode>;
    recommendedMode: CollectionMode;
    /**
     * 推荐模式是否要求授权浏览器用户数据目录
     */
    requiresAuthorizedBrowser: boolean;
    /**
     * 当前后端是否提供该平台的外部 worker 适配入口
     */
    externalWorkerAvailable: boolean;
    setupSummary: string;
};

