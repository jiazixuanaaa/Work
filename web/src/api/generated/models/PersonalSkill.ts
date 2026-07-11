/* generated using openapi-typescript-codegen -- do not edit */
/* istanbul ignore file */
/* tslint:disable */
/* eslint-disable */
import type { SkillCategory } from './SkillCategory';
export type PersonalSkill = {
    id: number;
    skillId?: number | null;
    skillName: string;
    normalizedName: string;
    category: SkillCategory;
    currentLevel: number;
    targetLevel: number;
    priorityEnabled: boolean;
    note: string;
    updatedAt: string;
};

