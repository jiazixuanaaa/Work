package com.example.boss.service.impl;

import com.example.boss.dto.SearchConditionQueryRequest;
import com.example.boss.dto.SearchConditionRequest;
import com.example.boss.dto.SearchConditionResponse;
import com.example.boss.entity.JobDirectionEntity;
import com.example.boss.entity.SearchConditionEntity;
import com.example.boss.enums.CityScope;
import com.example.boss.repository.DirectionRepository;
import com.example.boss.repository.SearchConditionRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for search condition response contract boundaries.
 */
class SearchConditionServiceImplTests {

    private final SearchConditionRepository searchConditionRepository = mock(SearchConditionRepository.class);

    private final DirectionRepository directionRepository = mock(DirectionRepository.class);

    private final SearchConditionServiceImpl service = new SearchConditionServiceImpl(
            searchConditionRepository,
            directionRepository);

    /**
     * Verifies search condition responses skip invalid rows and sanitize required fields.
     */
    @Test
    void listSkipsInvalidRowsAndSanitizesResponseFields() {
        SearchConditionEntity valid = searchCondition();
        valid.setKeyword(" Java ");
        valid.setCityScope(" CITY ");
        valid.setCityName(null);
        valid.setExperience(" 3 years ");
        valid.setSalaryRange(null);
        valid.setEnabled(null);
        SearchConditionEntity invalid = searchCondition();
        invalid.setId(2L);
        invalid.setCityScope("unknown");
        JobDirectionEntity direction = new JobDirectionEntity();
        direction.setId(1L);
        direction.setName(null);
        direction.setEnabled(false);
        when(directionRepository.mapById()).thenReturn(Map.of(1L, direction));
        when(searchConditionRepository.list(null, null)).thenReturn(List.of(valid, invalid));

        List<SearchConditionResponse> responses = service.list(new SearchConditionQueryRequest());

        assertThat(responses).singleElement().satisfies(response -> {
            assertThat(response.getId()).isEqualTo(1L);
            assertThat(response.getDirectionId()).isEqualTo(1L);
            assertThat(response.getDirectionName()).isEmpty();
            assertThat(response.getKeyword()).isEqualTo("Java");
            assertThat(response.getCityScope()).isEqualTo(CityScope.CITY.name());
            assertThat(response.getCityName()).isEmpty();
            assertThat(response.getExperience()).isEqualTo("3 years");
            assertThat(response.getSalaryRange()).isEmpty();
            assertThat(response.getEnabled()).isFalse();
            assertThat(response.getUpdatedAt()).isEqualTo(valid.getUpdatedAt());
        });
    }

    /**
     * Verifies writes preserve historical compatibility by requiring an existing direction only.
     */
    @Test
    void createAllowsAnExistingDisabledDirection() {
        JobDirectionEntity direction = new JobDirectionEntity();
        direction.setId(1L);
        direction.setName("Java后端");
        direction.setEnabled(false);
        when(directionRepository.getById(1L)).thenReturn(direction);

        SearchConditionResponse response = service.create(SearchConditionRequest.builder()
                .directionId(1L)
                .keyword("Java")
                .cityScope(CityScope.NATIONAL)
                .cityName("")
                .experience("")
                .salaryRange("")
                .enabled(true)
                .build());

        assertThat(response.getDirectionId()).isEqualTo(1L);
        assertThat(response.getDirectionName()).isEqualTo("Java后端");
        verify(searchConditionRepository).insert(any(SearchConditionEntity.class));
    }

    private SearchConditionEntity searchCondition() {
        SearchConditionEntity entity = new SearchConditionEntity();
        entity.setId(1L);
        entity.setDirectionId(1L);
        entity.setKeyword("Java");
        entity.setCityScope(CityScope.NATIONAL.name());
        entity.setCityName("");
        entity.setExperience("");
        entity.setSalaryRange("");
        entity.setEnabled(Boolean.TRUE);
        entity.setUpdatedAt(LocalDateTime.of(2026, 7, 9, 10, 0));
        return entity;
    }
}
