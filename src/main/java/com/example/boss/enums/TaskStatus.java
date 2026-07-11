package com.example.boss.enums;

/**
 * Status shared by collection tasks and task runs.
 */
public enum TaskStatus {

    /**
     * Task has been created and waits to run.
     */
    PENDING,

    /**
     * Task is currently running.
     */
    RUNNING,

    /**
     * Task is waiting for manual login, captcha, or access-limit handling.
     */
    WAITING_MANUAL,

    /**
     * Task completed successfully.
     */
    SUCCESS,

    /**
     * Task has both successful and failed or waiting runs.
     */
    PARTIAL_SUCCESS,

    /**
     * Task failed.
     */
    FAILED,

    /**
     * Task was canceled.
     */
    CANCELED
}
