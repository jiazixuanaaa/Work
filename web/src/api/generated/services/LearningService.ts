/* generated using openapi-typescript-codegen -- do not edit */
/* istanbul ignore file */
/* tslint:disable */
/* eslint-disable */
import type { GenerateLearningRecommendationRequest } from '../models/GenerateLearningRecommendationRequest';
import type { LearningPlanListResponse } from '../models/LearningPlanListResponse';
import type { LearningRecommendationListResponse } from '../models/LearningRecommendationListResponse';
import type { CancelablePromise } from '../core/CancelablePromise';
import { OpenAPI } from '../core/OpenAPI';
import { request as __request } from '../core/request';
export class LearningService {
    /**
     * 查询学习推荐
     * @returns LearningRecommendationListResponse 学习推荐列表
     * @throws ApiError
     */
    public static listLearningRecommendations({
        directionId,
        startDate,
        endDate,
    }: {
        directionId: number,
        startDate: string,
        endDate: string,
    }): CancelablePromise<LearningRecommendationListResponse> {
        return __request(OpenAPI, {
            method: 'GET',
            url: '/api/learning/recommendations',
            query: {
                'directionId': directionId,
                'startDate': startDate,
                'endDate': endDate,
            },
        });
    }
    /**
     * 生成学习推荐
     * @returns LearningRecommendationListResponse 新生成的学习推荐列表
     * @throws ApiError
     */
    public static generateLearningRecommendations({
        requestBody,
    }: {
        requestBody: GenerateLearningRecommendationRequest,
    }): CancelablePromise<LearningRecommendationListResponse> {
        return __request(OpenAPI, {
            method: 'POST',
            url: '/api/learning/recommendations/generate',
            body: requestBody,
            mediaType: 'application/json',
        });
    }
    /**
     * 查询 3 个月学习路线
     * @returns LearningPlanListResponse 学习路线
     * @throws ApiError
     */
    public static listLearningPlan({
        directionId,
    }: {
        directionId: number,
    }): CancelablePromise<LearningPlanListResponse> {
        return __request(OpenAPI, {
            method: 'GET',
            url: '/api/learning/plan',
            query: {
                'directionId': directionId,
            },
        });
    }
}
