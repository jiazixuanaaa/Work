/* generated using openapi-typescript-codegen -- do not edit */
/* istanbul ignore file */
/* tslint:disable */
/* eslint-disable */
import type { CollectionReadinessResponseWrapper } from '../models/CollectionReadinessResponseWrapper';
import type { CollectionTaskDetailResponse } from '../models/CollectionTaskDetailResponse';
import type { CollectionTaskPageResponse } from '../models/CollectionTaskPageResponse';
import type { CreateCollectionTaskRequest } from '../models/CreateCollectionTaskRequest';
import type { QuickStartCollectionRequest } from '../models/QuickStartCollectionRequest';
import type { TaskStatus } from '../models/TaskStatus';
import type { CancelablePromise } from '../core/CancelablePromise';
import { OpenAPI } from '../core/OpenAPI';
import { request as __request } from '../core/request';
export class CollectionTaskService {
    /**
     * 创建采集任务
     * @returns CollectionTaskDetailResponse 创建后的采集任务详情
     * @throws ApiError
     */
    public static createCollectionTask({
        requestBody,
    }: {
        requestBody: CreateCollectionTaskRequest,
    }): CancelablePromise<CollectionTaskDetailResponse> {
        return __request(OpenAPI, {
            method: 'POST',
            url: '/api/collection/tasks',
            body: requestBody,
            mediaType: 'application/json',
        });
    }
    /**
     * 分页查询采集任务
     * @returns CollectionTaskPageResponse 采集任务分页
     * @throws ApiError
     */
    public static pageCollectionTasks({
        pageNo = 1,
        pageSize = 20,
        status,
        startDate,
        endDate,
    }: {
        pageNo?: number,
        pageSize?: number,
        status?: TaskStatus,
        startDate?: string,
        endDate?: string,
    }): CancelablePromise<CollectionTaskPageResponse> {
        return __request(OpenAPI, {
            method: 'GET',
            url: '/api/collection/tasks',
            query: {
                'pageNo': pageNo,
                'pageSize': pageSize,
                'status': status,
                'startDate': startDate,
                'endDate': endDate,
            },
        });
    }
    /**
     * 一键创建全范围采集任务
     * @returns CollectionTaskDetailResponse 创建后的采集任务详情
     * @throws ApiError
     */
    public static quickStartCollectionTask({
        requestBody,
    }: {
        requestBody?: QuickStartCollectionRequest,
    }): CancelablePromise<CollectionTaskDetailResponse> {
        return __request(OpenAPI, {
            method: 'POST',
            url: '/api/collection/tasks/quick-start',
            body: requestBody,
            mediaType: 'application/json',
        });
    }
    /**
     * 查询一键采集就绪状态
     * @returns CollectionReadinessResponseWrapper 一键采集就绪状态
     * @throws ApiError
     */
    public static getCollectionReadiness(): CancelablePromise<CollectionReadinessResponseWrapper> {
        return __request(OpenAPI, {
            method: 'GET',
            url: '/api/collection/tasks/readiness',
        });
    }
    /**
     * 查询采集任务详情
     * @returns CollectionTaskDetailResponse 采集任务详情
     * @throws ApiError
     */
    public static getCollectionTask({
        id,
    }: {
        id: number,
    }): CancelablePromise<CollectionTaskDetailResponse> {
        return __request(OpenAPI, {
            method: 'GET',
            url: '/api/collection/tasks/{id}',
            path: {
                'id': id,
            },
        });
    }
    /**
     * 人工处理后继续采集任务
     * @returns CollectionTaskDetailResponse 继续后的采集任务详情
     * @throws ApiError
     */
    public static resumeCollectionTask({
        id,
    }: {
        id: number,
    }): CancelablePromise<CollectionTaskDetailResponse> {
        return __request(OpenAPI, {
            method: 'POST',
            url: '/api/collection/tasks/{id}/resume',
            path: {
                'id': id,
            },
        });
    }
    /**
     * 取消采集任务
     * @returns CollectionTaskDetailResponse 取消后的采集任务详情
     * @throws ApiError
     */
    public static cancelCollectionTask({
        id,
    }: {
        id: number,
    }): CancelablePromise<CollectionTaskDetailResponse> {
        return __request(OpenAPI, {
            method: 'POST',
            url: '/api/collection/tasks/{id}/cancel',
            path: {
                'id': id,
            },
        });
    }
}
