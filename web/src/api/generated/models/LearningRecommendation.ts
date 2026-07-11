/* generated using openapi-typescript-codegen -- do not edit */
/* istanbul ignore file */
/* tslint:disable */
/* eslint-disable */
import type { SkillCategory } from './SkillCategory';
export type LearningRecommendation = {
    id: number;
    directionId: number;
    directionName: string;
    skillName: string;
    normalizedName: string;
    category: SkillCategory;
    statStartDate: string;
    statEndDate: string;
    priorityScore: number;
    marketHeatScore: number;
    trendGrowthScore: number;
    personalGapScore: number;
    salarySignalScore: number;
    foundationWeightScore: number;
    currentLevel: number;
    targetLevel: number;
    evidenceSummary: string;
    aiExplanation: string;
    generatedAt: string;
};

