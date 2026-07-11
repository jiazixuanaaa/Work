<script setup lang="ts">
import { ElMessage } from 'element-plus/es/components/message/index'
import { onBeforeUnmount, onMounted, ref } from 'vue'

import { SkillService, type SkillCategory, type SkillRankingItem } from '@/api/generated'
import { resolveApiError, unwrapData, type ApiFailure } from '@/api/client'
import ApiErrorAlert from '@/components/ApiErrorAlert.vue'
import PageContainer from '@/components/PageContainer.vue'
import { useDictionaryStore } from '@/stores/dictionaries'
import { getSkillCategoryLabel, skillCategoryOptions } from '@/utils/constants'
import {
  formatCount,
  formatPercent,
  formatEmpty,
  formatNormalizedName,
  formatSalaryRange,
  isCompleteDateRange,
  normalizeDateRange,
  recentDateRange
} from '@/utils/format'

const dictionaries = useDictionaryStore()
const dateRange = ref<[string, string] | null>(recentDateRange())
const directionId = ref<number>()
const platformId = ref<number>()
const category = ref<SkillCategory>()
const loading = ref(false)
const error = ref<ApiFailure | null>(null)
const records = ref<SkillRankingItem[]>([])
let rankingRequestToken = 0
let componentActive = true

type RankingScope = {
  directionId: number
  platformId: number | undefined
  category: SkillCategory | undefined
  startDate: string
  endDate: string
}

function getCurrentDateRange() {
  dateRange.value = normalizeDateRange(dateRange.value)
  return dateRange.value
}

function isCurrentRankingScope(scope: RankingScope) {
  if (
    directionId.value !== scope.directionId ||
    platformId.value !== scope.platformId ||
    category.value !== scope.category ||
    !isCompleteDateRange(dateRange.value)
  ) {
    return false
  }

  const [currentStartDate, currentEndDate] = dateRange.value

  return currentStartDate === scope.startDate && currentEndDate === scope.endDate
}

function invalidateRankingResults() {
  if (!componentActive) {
    return
  }

  rankingRequestToken += 1
  records.value = []
  error.value = null
  loading.value = false
}

async function loadRanking(options: { silent?: boolean } = {}) {
  if (!componentActive || dictionaries.loading) {
    return
  }

  const requestToken = ++rankingRequestToken
  error.value = null
  const dictionariesReady = await dictionaries.ensureDictionariesLoaded()

  if (!componentActive || requestToken !== rankingRequestToken || !dictionariesReady) {
    return
  }

  const currentDirectionId = directionId.value

  if (!currentDirectionId) {
    records.value = []
    loading.value = false
    if (!options.silent) {
      ElMessage.warning('请选择方向')
    }
    return
  }

  const [startDate, endDate] = getCurrentDateRange()
  const currentPlatformId = platformId.value
  const currentCategory = category.value
  const scope = {
    directionId: currentDirectionId,
    platformId: currentPlatformId,
    category: currentCategory,
    startDate,
    endDate
  }
  const params = {
    directionId: currentDirectionId,
    platformId: currentPlatformId,
    startDate,
    endDate,
    category: currentCategory
  }
  loading.value = true
  error.value = null

  try {
    const response = await SkillService.listSkillRanking(params)

    if (
      !componentActive ||
      requestToken !== rankingRequestToken ||
      !isCurrentRankingScope(scope)
    ) {
      return
    }

    records.value = unwrapData(response)
  } catch (currentError) {
    if (
      !componentActive ||
      requestToken !== rankingRequestToken ||
      !isCurrentRankingScope(scope)
    ) {
      return
    }

    error.value = resolveApiError(currentError)
  } finally {
    if (componentActive && requestToken === rankingRequestToken) {
      loading.value = false
    }
  }
}

onBeforeUnmount(() => {
  componentActive = false
  rankingRequestToken += 1
})

onMounted(async () => {
  await dictionaries.loadDictionaries()
})
</script>

<template>
  <PageContainer title="技能排行榜">
    <div class="filter-bar">
      <ElSelect
        v-model="directionId"
        placeholder="方向"
        class="filter-item"
        :loading="dictionaries.loading"
        :disabled="dictionaries.loading"
        @change="invalidateRankingResults"
      >
        <ElOption
          v-for="direction in dictionaries.directions"
          :key="direction.id"
          :label="direction.name"
          :value="direction.id"
        />
      </ElSelect>
      <ElSelect
        v-model="platformId"
        clearable
        placeholder="全部平台"
        class="filter-item"
        :loading="dictionaries.loading"
        :disabled="dictionaries.loading"
        @change="invalidateRankingResults"
      >
        <ElOption
          v-for="platform in dictionaries.platforms"
          :key="platform.id"
          :label="platform.name"
          :value="platform.id"
        />
      </ElSelect>
      <ElSelect
        v-model="category"
        clearable
        placeholder="分类"
        class="filter-item"
        @change="invalidateRankingResults"
      >
        <ElOption
          v-for="item in skillCategoryOptions"
          :key="item.value"
          :label="item.label"
          :value="item.value"
        />
      </ElSelect>
      <ElDatePicker
        v-model="dateRange"
        type="daterange"
        value-format="YYYY-MM-DD"
        start-placeholder="开始日期"
        end-placeholder="结束日期"
        class="filter-item-wide"
        @change="invalidateRankingResults"
      />
      <ElButton
        type="primary"
        :loading="loading || dictionaries.loading"
        :disabled="dictionaries.loading"
        @click="loadRanking()"
      >
        查询
      </ElButton>
    </div>

    <ApiErrorAlert :error="error || dictionaries.error" />

    <ElTable :data="records" :loading="loading" empty-text="当前范围内没有技能统计数据">
      <ElTableColumn prop="rankNo" label="排名" width="80" />
      <ElTableColumn label="技能" min-width="180">
        <template #default="{ row }">
          <div>{{ formatEmpty(row.skillName) }}</div>
          <div v-if="formatNormalizedName(row.skillName, row.normalizedName)" class="table-subtext">
            规范：{{ formatNormalizedName(row.skillName, row.normalizedName) }}
          </div>
        </template>
      </ElTableColumn>
      <ElTableColumn label="分类" width="130">
        <template #default="{ row }">
          {{ getSkillCategoryLabel(row.category) }}
        </template>
      </ElTableColumn>
      <ElTableColumn label="岗位数" width="120">
        <template #default="{ row }">{{ formatCount(row.jobCount) }}</template>
      </ElTableColumn>
      <ElTableColumn label="提及次数" width="120">
        <template #default="{ row }">{{ formatCount(row.mentionCount) }}</template>
      </ElTableColumn>
      <ElTableColumn label="平均置信度" width="120">
        <template #default="{ row }">{{ formatPercent(row.avgConfidence) }}</template>
      </ElTableColumn>
      <ElTableColumn label="平均月薪" width="180">
        <template #default="{ row }">
          {{ formatSalaryRange(row.avgSalaryMin, row.avgSalaryMax) }}
        </template>
      </ElTableColumn>
      <ElTableColumn label="趋势变化" width="120">
        <template #default="{ row }">{{ formatPercent(row.trendChangeRate) }}</template>
      </ElTableColumn>
    </ElTable>
  </PageContainer>
</template>
