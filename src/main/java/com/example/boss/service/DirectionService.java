package com.example.boss.service;

import com.example.boss.dto.DirectionResponse;
import java.util.List;

/**
 * Service for querying target job directions.
 */
public interface DirectionService {

    /**
     * Lists all target job directions for frontend configuration and filtering.
     *
     * @return direction response list
     */
    List<DirectionResponse> list();
}
