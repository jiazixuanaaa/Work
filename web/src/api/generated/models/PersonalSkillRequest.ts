/* generated using openapi-typescript-codegen -- do not edit */
/* istanbul ignore file */
/* tslint:disable */
/* eslint-disable */
import type { SkillCategory } from './SkillCategory';
export type PersonalSkillRequest = {
    skillName: string;
    category: SkillCategory;
    currentLevel: number;
    targetLevel: number;
    priorityEnabled: boolean;
    note?: string;
};

