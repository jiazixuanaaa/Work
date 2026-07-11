package com.example.boss.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.boss.entity.AppSettingEntity;
import com.example.boss.mapper.AppSettingMapper;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Repository;

/**
 * Data access facade for runtime application settings.
 */
@Repository
public class AppSettingRepository {

    private final AppSettingMapper appSettingMapper;

    /**
     * Creates the app setting repository.
     *
     * @param appSettingMapper app setting mapper
     */
    public AppSettingRepository(AppSettingMapper appSettingMapper) {
        this.appSettingMapper = appSettingMapper;
    }

    /**
     * Loads all persisted settings keyed by setting key.
     *
     * @return settings map without rows missing a key
     */
    public Map<String, String> loadAll() {
        return appSettingMapper.selectList(new LambdaQueryWrapper<>())
                .stream()
                .filter(entity -> entity.getSettingKey() != null && !entity.getSettingKey().isBlank())
                .collect(Collectors.toMap(
                        AppSettingEntity::getSettingKey,
                        entity -> entity.getSettingValue() == null ? "" : entity.getSettingValue(),
                        (left, right) -> right));
    }

    /**
     * Inserts or updates one setting value.
     *
     * @param key setting key
     * @param value setting value
     */
    public void upsert(String key, String value) {
        LocalDateTime now = LocalDateTime.now();
        AppSettingEntity existing = appSettingMapper.selectOne(new LambdaQueryWrapper<AppSettingEntity>()
                .eq(AppSettingEntity::getSettingKey, key));
        if (existing == null) {
            AppSettingEntity entity = new AppSettingEntity();
            entity.setSettingKey(key);
            entity.setSettingValue(value);
            entity.setCreatedAt(now);
            entity.setUpdatedAt(now);
            appSettingMapper.insert(entity);
            return;
        }
        existing.setSettingValue(value);
        existing.setUpdatedAt(now);
        appSettingMapper.updateById(existing);
    }

    /**
     * Persists a batch of settings in one call.
     *
     * @param values settings keyed by setting key
     */
    public void upsertAll(Map<String, String> values) {
        for (Map.Entry<String, String> entry : values.entrySet()) {
            upsert(entry.getKey(), entry.getValue());
        }
    }

    /**
     * Lists all raw setting rows.
     *
     * @return setting entities
     */
    public List<AppSettingEntity> listAll() {
        return appSettingMapper.selectList(new LambdaQueryWrapper<>());
    }
}
