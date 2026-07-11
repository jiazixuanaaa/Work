/* generated using openapi-typescript-codegen -- do not edit */
/* istanbul ignore file */
/* tslint:disable */
/* eslint-disable */
import type { LearningItemStatus } from './LearningItemStatus';
export type LearningPlanItem = {
    id: number;
    recommendationId?: number | null;
    directionId: number;
    directionName: string;
    weekNo: number;
    skillName: string;
    normalizedName: string;
    currentLevel: number;
    targetLevel: number;
    learningGoal: string;
    practiceTask: string;
    acceptanceCriteria: string;
    status: LearningItemStatus;
    plannedStartDate: string;
    plannedEndDate: string;
};

