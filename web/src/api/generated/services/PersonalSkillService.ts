/* generated using openapi-typescript-codegen -- do not edit */
/* istanbul ignore file */
/* tslint:disable */
/* eslint-disable */
import type { BooleanResponse } from '../models/BooleanResponse';
import type { PersonalSkillListResponse } from '../models/PersonalSkillListResponse';
import type { PersonalSkillRequest } from '../models/PersonalSkillRequest';
import type { PersonalSkillResponse } from '../models/PersonalSkillResponse';
import type { SkillCategory } from '../models/SkillCategory';
import type { CancelablePromise } from '../core/CancelablePromise';
import { OpenAPI } from '../core/OpenAPI';
import { request as __request } from '../core/request';
export class PersonalSkillService {
    /**
     * 查询个人技能画像
     * @returns PersonalSkillListResponse 个人技能列表
     * @throws ApiError
     */
    public static listPersonalSkills({
        category,
        keyword,
    }: {
        category?: SkillCategory,
        keyword?: string,
    }): CancelablePromise<PersonalSkillListResponse> {
        return __request(OpenAPI, {
            method: 'GET',
            url: '/api/personal-skills',
            query: {
                'category': category,
                'keyword': keyword,
            },
        });
    }
    /**
     * 创建个人技能
     * @returns PersonalSkillResponse 创建后的个人技能
     * @throws ApiError
     */
    public static createPersonalSkill({
        requestBody,
    }: {
        requestBody: PersonalSkillRequest,
    }): CancelablePromise<PersonalSkillResponse> {
        return __request(OpenAPI, {
            method: 'POST',
            url: '/api/personal-skills',
            body: requestBody,
            mediaType: 'application/json',
        });
    }
    /**
     * 更新个人技能
     * @returns PersonalSkillResponse 更新后的个人技能
     * @throws ApiError
     */
    public static updatePersonalSkill({
        id,
        requestBody,
    }: {
        id: number,
        requestBody: PersonalSkillRequest,
    }): CancelablePromise<PersonalSkillResponse> {
        return __request(OpenAPI, {
            method: 'PUT',
            url: '/api/personal-skills/{id}',
            path: {
                'id': id,
            },
            body: requestBody,
            mediaType: 'application/json',
        });
    }
    /**
     * 删除个人技能
     * @returns BooleanResponse 删除结果
     * @throws ApiError
     */
    public static deletePersonalSkill({
        id,
    }: {
        id: number,
    }): CancelablePromise<BooleanResponse> {
        return __request(OpenAPI, {
            method: 'DELETE',
            url: '/api/personal-skills/{id}',
            path: {
                'id': id,
            },
        });
    }
}
