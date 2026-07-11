/* generated using openapi-typescript-codegen -- do not edit */
/* istanbul ignore file */
/* tslint:disable */
/* eslint-disable */
import type { CollectionMode } from './CollectionMode';
export type PlatformCollectionReadiness = {
    platformId: number;
    platformCode: string;
    platformName: string;
    collectionMode: CollectionMode;
    /**
     * 该平台是否通过采集器注册与本地配置静态预检；不保证登录态、验证码、网络、页面结构或本次执行成功
     */
    ready: boolean;
    statusMessage: string;
    nextAction: string;
};

