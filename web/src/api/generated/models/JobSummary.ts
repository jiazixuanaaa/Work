/* generated using openapi-typescript-codegen -- do not edit */
/* istanbul ignore file */
/* tslint:disable */
/* eslint-disable */
export type JobSummary = {
    id: number;
    title: string;
    companyName: string;
    platformId: number;
    platformName: string;
    directionId: number;
    directionName: string;
    city: string;
    salaryText: string;
    /**
     * Parsed monthly salary minimum in RMB. Null when salary text cannot be parsed.
     */
    salaryMin?: number | null;
    /**
     * Parsed monthly salary maximum in RMB. Null when salary text cannot be parsed.
     */
    salaryMax?: number | null;
    experienceRequirement: string;
    educationRequirement: string;
    detailUrl: string;
    lastSeenAt: string;
};

