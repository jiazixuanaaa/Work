/* generated using openapi-typescript-codegen -- do not edit */
/* istanbul ignore file */
/* tslint:disable */
/* eslint-disable */
import type { TaskStatus } from './TaskStatus';
export type CollectionTaskRun = {
    id: number;
    platformId: number;
    platformName: string;
    directionId: number;
    directionName: string;
    searchConditionId?: number;
    keyword: string;
    status: TaskStatus;
    pageCount: number;
    fetchedCount: number;
    savedCount: number;
    failureType: string | null;
    failureMessage?: string | null;
    manualActionHint: string;
    startedAt?: string | null;
    finishedAt?: string | null;
};

