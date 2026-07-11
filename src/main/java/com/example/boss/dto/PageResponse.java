package com.example.boss.dto;

import java.util.List;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Uniform page payload used inside {@link ApiResponse}.
 *
 * @param <T> record item type
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public class PageResponse<T> {

    private List<T> records;

    private Integer pageNo;

    private Integer pageSize;

    private Long total;
}
