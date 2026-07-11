/* generated using openapi-typescript-codegen -- do not edit */
/* istanbul ignore file */
/* tslint:disable */
/* eslint-disable */
import type { JobSkill } from './JobSkill';
import type { JobSnapshot } from './JobSnapshot';
import type { JobSummary } from './JobSummary';
export type JobDetail = (JobSummary & {
    latestSnapshot: JobSnapshot;
    skills: Array<JobSkill>;
    snapshots: Array<JobSnapshot>;
});

