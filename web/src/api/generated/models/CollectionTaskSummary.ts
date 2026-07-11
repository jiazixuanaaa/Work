/* generated using openapi-typescript-codegen -- do not edit */
/* istanbul ignore file */
/* tslint:disable */
/* eslint-disable */
import type { TaskStatus } from './TaskStatus';
import type { TriggerType } from './TriggerType';
export type CollectionTaskSummary = {
    id: number;
    taskNo: string;
    triggerType: TriggerType;
    taskDate: string;
    status: TaskStatus;
    startedAt?: string | null;
    finishedAt?: string | null;
    totalFetched: number;
    totalSaved: number;
    failureMessage?: string | null;
    createdAt: string;
    updatedAt: string;
};

