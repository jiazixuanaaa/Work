/* generated using openapi-typescript-codegen -- do not edit */
/* istanbul ignore file */
/* tslint:disable */
/* eslint-disable */
import type { SkillRankingItem } from './SkillRankingItem';
import type { TaskStatus } from './TaskStatus';
export type DashboardOverview = {
    todayJobCount: number;
    todaySnapshotCount: number;
    skillCount: number;
    highPriorityRecommendationCount: number;
    latestTaskStatus: TaskStatus;
    topSkills: Array<SkillRankingItem>;
};

