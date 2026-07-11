package com.example.boss.controller;

import com.example.boss.dto.ApiResponse;
import com.example.boss.dto.PersonalSkillQueryRequest;
import com.example.boss.dto.PersonalSkillRequest;
import com.example.boss.dto.PersonalSkillResponse;
import com.example.boss.service.PersonalSkillService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * HTTP API for personal skill profile management.
 */
@RestController
@RequestMapping("/api/personal-skills")
public class PersonalSkillController {

    private final PersonalSkillService personalSkillService;

    /**
     * Creates the personal skill controller.
     *
     * @param personalSkillService personal skill service
     */
    public PersonalSkillController(PersonalSkillService personalSkillService) {
        this.personalSkillService = personalSkillService;
    }

    /**
     * Lists personal skills.
     *
     * @param request query request
     * @return personal skill list response
     */
    @GetMapping
    public ApiResponse<List<PersonalSkillResponse>> list(@ModelAttribute PersonalSkillQueryRequest request) {
        return ApiResponse.ok(personalSkillService.list(request));
    }

    /**
     * Creates a personal skill.
     *
     * @param request create request
     * @return created personal skill response
     */
    @PostMapping
    public ApiResponse<PersonalSkillResponse> create(@Valid @RequestBody PersonalSkillRequest request) {
        return ApiResponse.ok(personalSkillService.create(request));
    }

    /**
     * Updates a personal skill.
     *
     * @param id personal skill id
     * @param request update request
     * @return updated personal skill response
     */
    @PutMapping("/{id}")
    public ApiResponse<PersonalSkillResponse> update(@PathVariable Long id,
                                                     @Valid @RequestBody PersonalSkillRequest request) {
        return ApiResponse.ok(personalSkillService.update(id, request));
    }

    /**
     * Deletes a personal skill.
     *
     * @param id personal skill id
     * @return deletion result response
     */
    @DeleteMapping("/{id}")
    public ApiResponse<Boolean> delete(@PathVariable Long id) {
        return ApiResponse.ok(personalSkillService.delete(id));
    }
}
