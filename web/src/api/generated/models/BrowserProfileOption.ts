/* generated using openapi-typescript-codegen -- do not edit */
/* istanbul ignore file */
/* tslint:disable */
/* eslint-disable */
export type BrowserProfileOption = {
    /**
     * 浏览器稳定编码，例如 chrome、edge、chromium
     */
    browserCode: string;
    /**
     * 用户可读浏览器名称
     */
    browserName: string;
    /**
     * 后端在本机自动检测到的可读浏览器用户数据目录
     */
    userDataDir: string;
    /**
     * 是否为后端推荐的首选目录
     */
    recommended: boolean;
    /**
     * 登录平台和释放浏览器目录的操作提示
     */
    setupHint: string;
};

