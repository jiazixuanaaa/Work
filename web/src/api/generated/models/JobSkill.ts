/* generated using openapi-typescript-codegen -- do not edit */
/* istanbul ignore file */
/* tslint:disable */
/* eslint-disable */
import type { SkillCategory } from './SkillCategory';
export type JobSkill = {
    id: number;
    skillName: string;
    normalizedName?: string;
    category: SkillCategory;
    confidence: number;
    evidence: string;
    source: string;
};

