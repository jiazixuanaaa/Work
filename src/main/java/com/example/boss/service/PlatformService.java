package com.example.boss.service;

import com.example.boss.dto.PlatformResponse;
import java.util.List;

/**
 * Service for querying recruiting platforms.
 */
public interface PlatformService {

    /**
     * Lists all recruiting platforms for frontend configuration and filtering.
     *
     * @return platform response list
     */
    List<PlatformResponse> list();
}
