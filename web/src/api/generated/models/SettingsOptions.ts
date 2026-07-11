/* generated using openapi-typescript-codegen -- do not edit */
/* istanbul ignore file */
/* tslint:disable */
/* eslint-disable */
import type { BrowserProfileOption } from './BrowserProfileOption';
import type { CollectionPlatformOption } from './CollectionPlatformOption';
import type { LlmProviderOption } from './LlmProviderOption';
export type SettingsOptions = {
    llmProviders: Array<LlmProviderOption>;
    /**
     * 后端在当前机器自动检测到的浏览器用户数据目录；前端普通模式应以下拉选择展示
     */
    browserProfiles: Array<BrowserProfileOption>;
    /**
     * 自动检测结果说明；无结果时引导到高级手动路径配置
     */
    browserProfileDiscoveryMessage: string;
    collectionPlatformNames: Array<string>;
    /**
     * 各招聘平台支持的真实采集模式和用户配置说明
     */
    collectionPlatforms: Array<CollectionPlatformOption>;
    /**
     * BOSS 外部 worker 命令示例；前端只展示提示，不自动安装第三方工具
     */
    bossExternalCollectorCommandExamples: Array<string>;
    /**
     * BOSS 外部 worker stdout JSON 输出契约说明
     */
    bossExternalCollectorOutputContract: string;
};

