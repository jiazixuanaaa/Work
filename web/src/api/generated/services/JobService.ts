/* generated using openapi-typescript-codegen -- do not edit */
/* istanbul ignore file */
/* tslint:disable */
/* eslint-disable */
import type { JobDetailResponse } from '../models/JobDetailResponse';
import type { JobPageResponse } from '../models/JobPageResponse';
import type { CancelablePromise } from '../core/CancelablePromise';
import { OpenAPI } from '../core/OpenAPI';
import { request as __request } from '../core/request';
export class JobService {
    /**
     * 分页查询岗位
     * @returns JobPageResponse 岗位分页
     * @throws ApiError
     */
    public static pageJobs({
        pageNo = 1,
        pageSize = 20,
        directionId,
        platformId,
        skillName,
        city,
        keyword,
        startDate,
        endDate,
    }: {
        pageNo?: number,
        pageSize?: number,
        directionId?: number,
        platformId?: number,
        skillName?: string,
        city?: string,
        keyword?: string,
        startDate?: string,
        endDate?: string,
    }): CancelablePromise<JobPageResponse> {
        return __request(OpenAPI, {
            method: 'GET',
            url: '/api/jobs',
            query: {
                'pageNo': pageNo,
                'pageSize': pageSize,
                'directionId': directionId,
                'platformId': platformId,
                'skillName': skillName,
                'city': city,
                'keyword': keyword,
                'startDate': startDate,
                'endDate': endDate,
            },
        });
    }
    /**
     * 查询岗位详情
     * @returns JobDetailResponse 岗位详情
     * @throws ApiError
     */
    public static getJob({
        id,
    }: {
        id: number,
    }): CancelablePromise<JobDetailResponse> {
        return __request(OpenAPI, {
            method: 'GET',
            url: '/api/jobs/{id}',
            path: {
                'id': id,
            },
        });
    }
}
