package com.example.boss.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.boss.entity.JobPostingSnapshotEntity;
import java.util.List;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * MyBatis-Plus mapper for job posting snapshots.
 */
public interface JobPostingSnapshotMapper extends BaseMapper<JobPostingSnapshotEntity> {

    /**
     * Selects recent snapshot ids that do not have a successful extraction task for the given model and prompt.
     *
     * @param model LLM model name
     * @param promptVersion extraction prompt version
     * @param limit maximum candidate count
     * @return extraction candidate snapshot ids
     */
    @Select("""
            SELECT snapshot.id
            FROM job_posting_snapshot snapshot
            LEFT JOIN skill_extraction_task task
                ON task.snapshot_id = snapshot.id
                AND task.model = #{model}
                AND task.prompt_version = #{promptVersion}
            WHERE task.id IS NULL OR task.status <> 'SUCCESS'
            ORDER BY snapshot.created_at DESC, snapshot.id DESC
            LIMIT #{limit}
            """)
    List<Long> selectExtractionCandidateSnapshotIds(@Param("model") String model,
                                                    @Param("promptVersion") String promptVersion,
                                                    @Param("limit") int limit);
}
