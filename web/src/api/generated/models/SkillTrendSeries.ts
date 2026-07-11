/* generated using openapi-typescript-codegen -- do not edit */
/* istanbul ignore file */
/* tslint:disable */
/* eslint-disable */
import type { SkillCategory } from './SkillCategory';
import type { SkillTrendPoint } from './SkillTrendPoint';
export type SkillTrendSeries = {
    skillName: string;
    normalizedName: string;
    category: SkillCategory;
    points: Array<SkillTrendPoint>;
};

