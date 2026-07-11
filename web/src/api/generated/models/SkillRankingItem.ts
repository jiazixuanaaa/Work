/* generated using openapi-typescript-codegen -- do not edit */
/* istanbul ignore file */
/* tslint:disable */
/* eslint-disable */
import type { SkillCategory } from './SkillCategory';
export type SkillRankingItem = {
    rankNo: number;
    skillName: string;
    normalizedName: string;
    category: SkillCategory;
    jobCount: number;
    mentionCount: number;
    avgConfidence: number;
    avgSalaryMin?: number | null;
    avgSalaryMax?: number | null;
    trendChangeRate: number;
};

