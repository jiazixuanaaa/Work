<script setup lang="ts">
import { ElMessage } from 'element-plus/es/components/message/index'
import { onBeforeUnmount, onMounted, ref } from 'vue'

import { LearningService, type LearningRecommendation } from '@/api/generated'
import { resolveApiError, unwrapData, type ApiFailure } from '@/api/client'
import ApiErrorAlert from '@/components/ApiErrorAlert.vue'
import PageContainer from '@/components/PageContainer.vue'
import { useDictionaryStore } from '@/stores/dictionaries'
import { getSkillCategoryLabel, getSkillLevelLabel } from '@/utils/constants'
import {
  formatDate,
  formatDateTime,
  formatEmpty,
  formatNormalizedName,
  formatScore,
  isCompleteDateRange,
  normalizeDateRange,
  recentDateRange
} from '@/utils/format'

const dictionaries = useDictionaryStore()
const dateRange = ref<[string, string] | null>(recentDateRange())
const directionId = ref<number>()
const loading = ref(false)
const generating = ref(false)
const error = ref<ApiFailure | null>(null)
const records = ref<LearningRecommendation[]>([])
let recommendationsRequestToken = 0
let loadRecommendationsToken = 0
let generateRecommendationsToken = 0
let componentActive = true

type RecommendationScope = {
  directionId: number
  startDate: string
  endDate: string
}

function getCurrentDateRange() {
  dateRange.value = normalizeDateRange(dateRange.value)
  return dateRange.value
}

function isCurrentRecommendationScope(scope: RecommendationScope) {
  if (directionId.value !== scope.directionId || !isCompleteDateRange(dateRange.value)) {
    return false
  }

  const [currentStartDate, currentEndDate] = dateRange.value

  return currentStartDate === scope.startDate && currentEndDate === scope.endDate
}

function invalidateRecommendationResults() {
  if (!componentActive) {
    return
  }

  recommendationsRequestToken += 1
  records.value = []
  error.value = null
  loading.value = false
}

async function loadRecommendations(options: { silent?: boolean } = {}) {
  if (!componentActive || dictionaries.loading) {
    return
  }

  const requestToken = ++recommendationsRequestToken
  const loadToken = ++loadRecommendationsToken
  error.value = null
  const dictionariesReady = await dictionaries.ensureDictionariesLoaded()

  if (!componentActive || requestToken !== recommendationsRequestToken || !dictionariesReady) {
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
  const scope = {
    directionId: currentDirectionId,
    startDate,
    endDate
  }
  loading.value = true
  error.value = null

  try {
    const response = await LearningService.listLearningRecommendations({
      directionId: currentDirectionId,
      startDate,
      endDate
    })

    if (
      !componentActive ||
      requestToken !== recommendationsRequestToken ||
      !isCurrentRecommendationScope(scope)
    ) {
      return
    }

    records.value = unwrapData(response).sort((a, b) => b.priorityScore - a.priorityScore)
  } catch (currentError) {
    if (
      !componentActive ||
      requestToken !== recommendationsRequestToken ||
      !isCurrentRecommendationScope(scope)
    ) {
      return
    }

    error.value = resolveApiError(currentError)
  } finally {
    if (componentActive && loadToken === loadRecommendationsToken) {
      loading.value = false
    }
  }
}

async function generateRecommendations() {
  if (!componentActive || generating.value || dictionaries.loading) {
    return
  }

  const requestToken = ++recommendationsRequestToken
  const generateToken = ++generateRecommendationsToken
  error.value = null
  const dictionariesReady = await dictionaries.ensureDictionariesLoaded()

  if (!componentActive || requestToken !== recommendationsRequestToken || !dictionariesReady) {
    return
  }

  if (!directionId.value) {
    ElMessage.warning('请选择方向')
    return
  }

  const currentDirectionId = directionId.value
  const [startDate, endDate] = getCurrentDateRange()
  const scope = {
    directionId: currentDirectionId,
    startDate,
    endDate
  }
  generating.value = true
  error.value = null

  try {
    const response = await LearningService.generateLearningRecommendations({
      requestBody: {
        directionId: currentDirectionId,
        startDate,
        endDate
      }
    })

    if (
      !componentActive ||
      requestToken !== recommendationsRequestToken ||
      !isCurrentRecommendationScope(scope)
    ) {
      return
    }

    records.value = unwrapData(response).sort((a, b) => b.priorityScore - a.priorityScore)
    if (records.value.length === 0) {
      ElMessage.warning('当前范围内没有技能统计数据，未生成学习推荐')
      return
    }
    ElMessage.success('学习推荐已生成')
  } catch (currentError) {
    if (
      !componentActive ||
      requestToken !== recommendationsRequestToken ||
      !isCurrentRecommendationScope(scope)
    ) {
      return
    }

    error.value = resolveApiError(currentError)
  } finally {
    if (componentActive && generateToken === generateRecommendationsToken) {
      generating.value = false
    }
  }
}

onBeforeUnmount(() => {
  componentActive = false
  recommendationsRequestToken += 1
  loadRecommendationsToken += 1
  generateRecommendationsToken += 1
})

onMounted(async () => {
  await dictionaries.loadDictionaries()
})
</script>

<template>
  <PageContainer title="学习优先级">
    <template #actions>
      <ElButton
        type="primary"
        :loading="generating || dictionaries.loading"
        :disabled="dictionaries.loading"
        @click="generateRecommendations"
      >
        生成学习推荐
      </ElButton>
    </template>

    <div class="filter-bar">
      <ElSelect
        v-model="directionId"
        placeholder="方向"
        class="filter-item"
        :loading="dictionaries.loading"
        :disabled="dictionaries.loading"
        @change="invalidateRecommendationResults"
      >
        <ElOption
          v-for="direction in dictionaries.directions"
          :key="direction.id"
          :label="direction.name"
          :value="direction.id"
        />
      </ElSelect>
      <ElDatePicker
        v-model="dateRange"
        type="daterange"
        value-format="YYYY-MM-DD"
        start-placeholder="开始日期"
        end-placeholder="结束日期"
        class="filter-item-wide"
        @change="invalidateRecommendationResults"
      />
      <ElButton
        type="primary"
        :loading="loading || dictionaries.loading"
        :disabled="dictionaries.loading"
        @click="loadRecommendations()"
      >
        查询
      </ElButton>
    </div>

    <ApiErrorAlert :error="error || dictionaries.error" />

    <ElTable :data="records" :loading="loading" empty-text="暂无学习推荐，请先生成推荐">
      <ElTableColumn type="index" label="排名" width="80" fixed="left" />
      <ElTableColumn prop="id" label="推荐ID" width="100" />
      <ElTableColumn label="方向" width="160">
        <template #default="{ row }">
          <div>{{ formatEmpty(row.directionName) }}</div>
          <div class="table-subtext">ID：{{ formatEmpty(row.directionId) }}</div>
        </template>
      </ElTableColumn>
      <ElTableColumn label="技能" min-width="180">
        <template #default="{ row }">
          <div>{{ formatEmpty(row.skillName) }}</div>
          <div v-if="formatNormalizedName(row.skillName, row.normalizedName)" class="table-subtext">
            规范：{{ formatNormalizedName(row.skillName, row.normalizedName) }}
          </div>
        </template>
      </ElTableColumn>
      <ElTableColumn label="分类" width="130">
        <template #default="{ row }">{{ getSkillCategoryLabel(row.category) }}</template>
      </ElTableColumn>
      <ElTableColumn label="优先级分" width="110">
        <template #default="{ row }">{{ formatScore(row.priorityScore) }}</template>
      </ElTableColumn>
      <ElTableColumn label="市场热度" width="110">
        <template #default="{ row }">{{ formatScore(row.marketHeatScore) }}</template>
      </ElTableColumn>
      <ElTableColumn label="趋势增长" width="110">
        <template #default="{ row }">{{ formatScore(row.trendGrowthScore) }}</template>
      </ElTableColumn>
      <ElTableColumn label="个人差距" width="110">
        <template #default="{ row }">{{ formatScore(row.personalGapScore) }}</template>
      </ElTableColumn>
      <ElTableColumn label="薪资信号" width="110">
        <template #default="{ row }">{{ formatScore(row.salarySignalScore) }}</template>
      </ElTableColumn>
      <ElTableColumn label="基础权重" width="110">
        <template #default="{ row }">{{ formatScore(row.foundationWeightScore) }}</template>
      </ElTableColumn>
      <ElTableColumn label="当前等级" width="180">
        <template #default="{ row }">{{ getSkillLevelLabel(row.currentLevel) }}</template>
      </ElTableColumn>
      <ElTableColumn label="目标等级" width="180">
        <template #default="{ row }">{{ getSkillLevelLabel(row.targetLevel) }}</template>
      </ElTableColumn>
      <ElTableColumn label="统计区间" width="220">
        <template #default="{ row }">
          {{ formatDate(row.statStartDate) }} - {{ formatDate(row.statEndDate) }}
        </template>
      </ElTableColumn>
      <ElTableColumn label="生成时间" width="180">
        <template #default="{ row }">{{ formatDateTime(row.generatedAt) }}</template>
      </ElTableColumn>
      <ElTableColumn label="市场证据" min-width="260" show-overflow-tooltip>
        <template #default="{ row }">{{ formatEmpty(row.evidenceSummary) }}</template>
      </ElTableColumn>
      <ElTableColumn label="解释" min-width="260" show-overflow-tooltip>
        <template #default="{ row }">{{ formatEmpty(row.aiExplanation) }}</template>
      </ElTableColumn>
    </ElTable>
  </PageContainer>
</template>
