/* generated using openapi-typescript-codegen -- do not edit */
/* istanbul ignore file */
/* tslint:disable */
/* eslint-disable */
import type { PlatformListResponse } from '../models/PlatformListResponse';
import type { CancelablePromise } from '../core/CancelablePromise';
import { OpenAPI } from '../core/OpenAPI';
import { request as __request } from '../core/request';
export class PlatformService {
    /**
     * 查询招聘平台列表
     * @returns PlatformListResponse 平台列表
     * @throws ApiError
     */
    public static listPlatforms(): CancelablePromise<PlatformListResponse> {
        return __request(OpenAPI, {
            method: 'GET',
            url: '/api/platforms',
        });
    }
}
