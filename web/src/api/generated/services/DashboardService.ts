/* generated using openapi-typescript-codegen -- do not edit */
/* istanbul ignore file */
/* tslint:disable */
/* eslint-disable */
import type { DashboardOverviewResponse } from '../models/DashboardOverviewResponse';
import type { DirectionComparisonListResponse } from '../models/DirectionComparisonListResponse';
import type { PlatformComparisonListResponse } from '../models/PlatformComparisonListResponse';
import type { CancelablePromise } from '../core/CancelablePromise';
import { OpenAPI } from '../core/OpenAPI';
import { request as __request } from '../core/request';
export class DashboardService {
    /**
     * 查询市场总览
     * @returns DashboardOverviewResponse 市场总览
     * @throws ApiError
     */
    public static getDashboardOverview({
        startDate,
        endDate,
        directionId,
    }: {
        startDate: string,
        endDate: string,
        directionId?: number,
    }): CancelablePromise<DashboardOverviewResponse> {
        return __request(OpenAPI, {
            method: 'GET',
            url: '/api/dashboard/overview',
            query: {
                'directionId': directionId,
                'startDate': startDate,
                'endDate': endDate,
            },
        });
    }
    /**
     * 查询平台对比
     * @returns PlatformComparisonListResponse 平台对比
     * @throws ApiError
     */
    public static listPlatformComparison({
        startDate,
        endDate,
        directionId,
    }: {
        startDate: string,
        endDate: string,
        directionId?: number,
    }): CancelablePromise<PlatformComparisonListResponse> {
        return __request(OpenAPI, {
            method: 'GET',
            url: '/api/dashboard/platform-comparison',
            query: {
                'directionId': directionId,
                'startDate': startDate,
                'endDate': endDate,
            },
        });
    }
    /**
     * 查询方向对比
     * @returns DirectionComparisonListResponse 方向对比
     * @throws ApiError
     */
    public static listDirectionComparison({
        startDate,
        endDate,
    }: {
        startDate: string,
        endDate: string,
    }): CancelablePromise<DirectionComparisonListResponse> {
        return __request(OpenAPI, {
            method: 'GET',
            url: '/api/dashboard/direction-comparison',
            query: {
                'startDate': startDate,
                'endDate': endDate,
            },
        });
    }
}
