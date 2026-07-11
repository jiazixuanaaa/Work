package com.example.boss.service;

import com.example.boss.dto.PersonalSkillQueryRequest;
import com.example.boss.dto.PersonalSkillRequest;
import com.example.boss.dto.PersonalSkillResponse;
import java.util.List;

/**
 * Service for maintaining personal skill profiles.
 */
public interface PersonalSkillService {

    /**
     * Lists personal skill profiles.
     *
     * @param request query request
     * @return personal skill responses
     */
    List<PersonalSkillResponse> list(PersonalSkillQueryRequest request);

    /**
     * Creates a personal skill profile.
     *
     * @param request create request
     * @return created personal skill
     */
    PersonalSkillResponse create(PersonalSkillRequest request);

    /**
     * Updates a personal skill profile.
     *
     * @param id personal skill id
     * @param request update request
     * @return updated personal skill
     */
    PersonalSkillResponse update(Long id, PersonalSkillRequest request);

    /**
     * Deletes a personal skill profile.
     *
     * @param id personal skill id
     * @return true when deleted
     */
    Boolean delete(Long id);
}
