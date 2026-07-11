/* generated using openapi-typescript-codegen -- do not edit */
/* istanbul ignore file */
/* tslint:disable */
/* eslint-disable */
import type { DirectionListResponse } from '../models/DirectionListResponse';
import type { CancelablePromise } from '../core/CancelablePromise';
import { OpenAPI } from '../core/OpenAPI';
import { request as __request } from '../core/request';
export class DirectionService {
    /**
     * 查询岗位方向列表
     * @returns DirectionListResponse 方向列表
     * @throws ApiError
     */
    public static listDirections(): CancelablePromise<DirectionListResponse> {
        return __request(OpenAPI, {
            method: 'GET',
            url: '/api/directions',
        });
    }
}
