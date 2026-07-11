/* generated using openapi-typescript-codegen -- do not edit */
/* istanbul ignore file */
/* tslint:disable */
/* eslint-disable */
import type { PlatformCollectionReadiness } from './PlatformCollectionReadiness';
export type CollectionReadiness = {
    /**
     * 全部启用平台是否通过采集器注册与本地配置静态预检并允许创建一键采集任务；不保证登录态、验证码、网络、页面结构或本次执行成功，任务仍可能进入 WAITING_MANUAL 或 FAILED
     */
    canStartTask: boolean;
    /**
     * 平台、方向和搜索条件是否具备创建高级定向任务的最低条件
     */
    canCreateTask: boolean;
    /**
     * 全部启用平台是否通过采集器注册与本地配置静态预检；与 canStartTask 保持一致，不保证本次执行成功
     */
    readyForRealCollection: boolean;
    /**
     * 授权浏览器采集全局开关；仅启用 BOSS 外部 worker 时可为 false 且 canStartTask 仍为 true
     */
    realCollectionEnabled: boolean;
    browserUserDataDirConfigured: boolean;
    browserUserDataDirExists: boolean;
    browserUserDataDirReadable: boolean;
    browserWindowVisible: boolean;
    /**
     * BOSS 外部 worker 是否启用
     */
    bossExternalCollectorEnabled: boolean;
    /**
     * BOSS 外部 worker 命令是否已配置
     */
    bossExternalCollectorCommandConfigured: boolean;
    /**
     * BOSS 外部 worker 命令入口和本地脚本路径是否通过后端静态检查
     */
    bossExternalCollectorCommandAvailable: boolean;
    /**
     * BOSS 外部 worker 命令静态检查结果说明
     */
    bossExternalCollectorCommandCheckMessage: string;
    browserUserDataDir: string;
    enabledPlatformCount: number;
    enabledDirectionCount: number;
    enabledSearchConditionCount: number;
    plannedRunCount: number;
    defaultTargetLimit: number;
    platformNames: Array<string>;
    directionNames: Array<string>;
    /**
     * 每个启用平台独立计算的采集模式和静态配置预检状态
     */
    platformReadiness: Array<PlatformCollectionReadiness>;
    blockingReasons: Array<string>;
    warnings: Array<string>;
    nextActions: Array<string>;
};

