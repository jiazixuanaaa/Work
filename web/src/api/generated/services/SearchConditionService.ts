/* generated using openapi-typescript-codegen -- do not edit */
/* istanbul ignore file */
/* tslint:disable */
/* eslint-disable */
import type { SearchConditionListResponse } from '../models/SearchConditionListResponse';
import type { SearchConditionRequest } from '../models/SearchConditionRequest';
import type { SearchConditionResponse } from '../models/SearchConditionResponse';
import type { CancelablePromise } from '../core/CancelablePromise';
import { OpenAPI } from '../core/OpenAPI';
import { request as __request } from '../core/request';
export class SearchConditionService {
    /**
     * 查询搜索条件
     * @returns SearchConditionListResponse 搜索条件列表
     * @throws ApiError
     */
    public static listSearchConditions({
        directionId,
        enabled,
    }: {
        directionId?: number,
        enabled?: boolean,
    }): CancelablePromise<SearchConditionListResponse> {
        return __request(OpenAPI, {
            method: 'GET',
            url: '/api/search-conditions',
            query: {
                'directionId': directionId,
                'enabled': enabled,
            },
        });
    }
    /**
     * 创建搜索条件
     * @returns SearchConditionResponse 创建后的搜索条件
     * @throws ApiError
     */
    public static createSearchCondition({
        requestBody,
    }: {
        requestBody: SearchConditionRequest,
    }): CancelablePromise<SearchConditionResponse> {
        return __request(OpenAPI, {
            method: 'POST',
            url: '/api/search-conditions',
            body: requestBody,
            mediaType: 'application/json',
        });
    }
    /**
     * 更新搜索条件
     * @returns SearchConditionResponse 更新后的搜索条件
     * @throws ApiError
     */
    public static updateSearchCondition({
        id,
        requestBody,
    }: {
        id: number,
        requestBody: SearchConditionRequest,
    }): CancelablePromise<SearchConditionResponse> {
        return __request(OpenAPI, {
            method: 'PUT',
            url: '/api/search-conditions/{id}',
            path: {
                'id': id,
            },
            body: requestBody,
            mediaType: 'application/json',
        });
    }
}
