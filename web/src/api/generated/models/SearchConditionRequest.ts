/* generated using openapi-typescript-codegen -- do not edit */
/* istanbul ignore file */
/* tslint:disable */
/* eslint-disable */
import type { CityScope } from './CityScope';
export type SearchConditionRequest = {
    directionId: number;
    keyword: string;
    cityScope: CityScope;
    cityName?: string;
    experience?: string;
    salaryRange?: string;
    enabled: boolean;
};

