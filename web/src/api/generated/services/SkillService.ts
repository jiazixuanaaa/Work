/* generated using openapi-typescript-codegen -- do not edit */
/* istanbul ignore file */
/* tslint:disable */
/* eslint-disable */
import type { SkillCategory } from '../models/SkillCategory';
import type { SkillRankingListResponse } from '../models/SkillRankingListResponse';
import type { SkillTrendListResponse } from '../models/SkillTrendListResponse';
import type { CancelablePromise } from '../core/CancelablePromise';
import { OpenAPI } from '../core/OpenAPI';
import { request as __request } from '../core/request';
export class SkillService {
    /**
     * 查询技能排行榜
     * @returns SkillRankingListResponse 技能排行榜
     * @throws ApiError
     */
    public static listSkillRanking({
        directionId,
        startDate,
        endDate,
        platformId,
        category,
    }: {
        directionId: number,
        startDate: string,
        endDate: string,
        platformId?: number,
        category?: SkillCategory,
    }): CancelablePromise<SkillRankingListResponse> {
        return __request(OpenAPI, {
            method: 'GET',
            url: '/api/skills/ranking',
            query: {
                'directionId': directionId,
                'platformId': platformId,
                'startDate': startDate,
                'endDate': endDate,
                'category': category,
            },
        });
    }
    /**
     * 查询技能趋势
     * @returns SkillTrendListResponse 技能趋势
     * @throws ApiError
     */
    public static listSkillTrends({
        directionId,
        skillNames,
        startDate,
        endDate,
        platformId,
    }: {
        directionId: number,
        skillNames: Array<string>,
        startDate: string,
        endDate: string,
        platformId?: number,
    }): CancelablePromise<SkillTrendListResponse> {
        return __request(OpenAPI, {
            method: 'GET',
            url: '/api/skills/trends',
            query: {
                'directionId': directionId,
                'platformId': platformId,
                'skillNames': skillNames,
                'startDate': startDate,
                'endDate': endDate,
            },
        });
    }
}
