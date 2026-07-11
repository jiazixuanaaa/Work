<script setup lang="ts">
import type { EChartsOption } from 'echarts'
import { ElMessage } from 'element-plus/es/components/message/index'
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'

import { SkillService, type SkillRankingItem, type SkillTrendSeries } from '@/api/generated'
import { resolveApiError, unwrapData, type ApiFailure } from '@/api/client'
import ApiErrorAlert from '@/components/ApiErrorAlert.vue'
import EChartPanel from '@/components/EChartPanel.vue'
import PageContainer from '@/components/PageContainer.vue'
import { useDictionaryStore } from '@/stores/dictionaries'
import { getSkillCategoryLabel } from '@/utils/constants'
import {
  formatCount,
  formatDate,
  formatEmpty,
  formatNormalizedName,
  isCompleteDateRange,
  normalizeDateRange,
  recentDateRange
} from '@/utils/format'

const dictionaries = useDictionaryStore()
const dateRange = ref<[string, string] | null>(recentDateRange())
const directionId = ref<number>()
const platformId = ref<number>()
const skillNames = ref<string[]>([])
const loading = ref(false)
const optionLoading = ref(false)
const error = ref<ApiFailure | null>(null)
const records = ref<SkillTrendSeries[]>([])
const candidateSkills = ref<SkillRankingItem[]>([])
const initialized = ref(false)
let candidateRequestToken = 0
let trendRequestToken = 0
let componentActive = true

type TrendBaseScope = {
  directionId: number
  platformId: number | undefined
  startDate: string
  endDate: string
}

type TrendScope = TrendBaseScope & {
  skillNames: string[]
}

const candidateSkillOptions = computed(() =>
  candidateSkills.value.slice(0, 20).map((item) => {
    const normalizedName = formatNormalizedName(item.skillName, item.normalizedName)

    return {
      value: item.skillName,
      label: [
        item.skillName,
        normalizedName ? `规范 ${normalizedName}` : '',
        `${item.jobCount} 岗`,
        getSkillCategoryLabel(item.category)
      ]
        .filter(Boolean)
        .join(' · ')
    }
  })
)

const trendRows = computed(() =>
  records.value
    .flatMap((series) =>
      series.points.map((point) => ({
        rowKey: `${series.skillName}-${point.statDate}`,
        skillName: series.skillName,
        normalizedName: series.normalizedName,
        category: series.category,
        statDate: point.statDate,
        jobCount: point.jobCount,
        mentionCount: point.mentionCount
      }))
    )
    .sort((left, right) => {
      const dateCompare = left.statDate.localeCompare(right.statDate)
      return dateCompare === 0 ? left.skillName.localeCompare(right.skillName) : dateCompare
    })
)

const chartOption = computed<EChartsOption>(() => {
  const dates = Array.from(
    new Set(records.value.flatMap((series) => series.points.map((point) => point.statDate)))
  ).sort()

  return {
    tooltip: { trigger: 'axis' },
    legend: { top: 0, type: 'scroll', tooltip: { show: true } },
    grid: { top: 58, right: 24, bottom: 48, left: 50 },
    xAxis: { type: 'category', data: dates, axisLabel: { rotate: 30 } },
    yAxis: { type: 'value' },
    // 只渲染有真实统计点的技能，避免 points 为空的 series 画出一条贴 x 轴的全 0 假线
    series: records.value
      .filter((series) => series.points.length > 0)
      .map((series) => {
        const normalizedName = formatNormalizedName(series.skillName, series.normalizedName)

        return {
          name: normalizedName ? `${series.skillName}（规范：${normalizedName}）` : series.skillName,
          type: 'line',
          smooth: true,
          // 缺失日期填 null 让折线在该点断裂，不再把没有统计的日期误绘成热度跌到 0
          data: dates.map(
            (date) => series.points.find((point) => point.statDate === date)?.jobCount ?? null
          )
        }
      })
  }
})

function getCurrentDateRange() {
  dateRange.value = normalizeDateRange(dateRange.value)
  return dateRange.value
}

function isCurrentTrendBaseScope(scope: TrendBaseScope) {
  if (
    directionId.value !== scope.directionId ||
    platformId.value !== scope.platformId ||
    !isCompleteDateRange(dateRange.value)
  ) {
    return false
  }

  const [currentStartDate, currentEndDate] = dateRange.value

  return currentStartDate === scope.startDate && currentEndDate === scope.endDate
}

function normalizeSkillNames(values: string[]) {
  return Array.from(
    new Set(values.map((name) => name.trim()).filter((name) => name.length > 0))
  ).slice(0, 5)
}

function isCurrentTrendScope(scope: TrendScope) {
  const currentSkillNames = normalizeSkillNames(skillNames.value)

  return (
    isCurrentTrendBaseScope(scope) &&
    currentSkillNames.length === scope.skillNames.length &&
    currentSkillNames.every((skillName, index) => skillName === scope.skillNames[index])
  )
}

function getNormalizedSkillNames() {
  const names = normalizeSkillNames(skillNames.value)

  skillNames.value = names

  return names
}

async function loadCandidateSkills(options: { autoSelect?: boolean; silent?: boolean } = {}) {
  if (!componentActive || dictionaries.loading) {
    return false
  }

  const requestToken = ++candidateRequestToken
  error.value = null
  const dictionariesReady = await dictionaries.ensureDictionariesLoaded()

  if (!componentActive || requestToken !== candidateRequestToken || !dictionariesReady) {
    return false
  }

  const currentDirectionId = directionId.value

  if (!currentDirectionId) {
    candidateSkills.value = []
    optionLoading.value = false
    if (!options.silent) {
      ElMessage.warning('请选择方向')
    }
    return false
  }

  const [startDate, endDate] = getCurrentDateRange()
  const scope = {
    directionId: currentDirectionId,
    platformId: platformId.value,
    startDate,
    endDate
  }
  const params = {
    directionId: scope.directionId,
    platformId: scope.platformId,
    startDate: scope.startDate,
    endDate: scope.endDate
  }
  optionLoading.value = true
  error.value = null

  try {
    const response = await SkillService.listSkillRanking(params)

    if (
      !componentActive ||
      requestToken !== candidateRequestToken ||
      !isCurrentTrendBaseScope(scope)
    ) {
      return false
    }

    candidateSkills.value = unwrapData(response)

    if (options.autoSelect && skillNames.value.length === 0) {
      skillNames.value = candidateSkills.value.slice(0, 5).map((item) => item.skillName)
    }

    return true
  } catch (currentError) {
    if (
      !componentActive ||
      requestToken !== candidateRequestToken ||
      !isCurrentTrendBaseScope(scope)
    ) {
      return false
    }

    error.value = resolveApiError(currentError)
    return false
  } finally {
    if (componentActive && requestToken === candidateRequestToken) {
      optionLoading.value = false
    }
  }
}

async function loadTrends() {
  if (!componentActive || dictionaries.loading) {
    return
  }

  error.value = null
  const dictionariesReady = await dictionaries.ensureDictionariesLoaded()

  if (!componentActive || !dictionariesReady) {
    return
  }

  const currentDirectionId = directionId.value

  if (!currentDirectionId) {
    records.value = []
    loading.value = false
    ElMessage.warning('请选择方向')
    return
  }

  const selectedSkillNames = getNormalizedSkillNames()

  if (selectedSkillNames.length === 0) {
    loading.value = false
    ElMessage.warning('请输入技能')
    return
  }

  const [startDate, endDate] = getCurrentDateRange()
  const scope = {
    directionId: currentDirectionId,
    platformId: platformId.value,
    skillNames: selectedSkillNames,
    startDate,
    endDate
  }
  const requestToken = ++trendRequestToken
  const params = {
    directionId: scope.directionId,
    platformId: scope.platformId,
    skillNames: scope.skillNames,
    startDate: scope.startDate,
    endDate: scope.endDate
  }
  loading.value = true
  error.value = null

  try {
    const response = await SkillService.listSkillTrends(params)

    if (
      !componentActive ||
      requestToken !== trendRequestToken ||
      !isCurrentTrendScope(scope)
    ) {
      return
    }

    records.value = unwrapData(response)
  } catch (currentError) {
    if (
      !componentActive ||
      requestToken !== trendRequestToken ||
      !isCurrentTrendScope(scope)
    ) {
      return
    }

    error.value = resolveApiError(currentError)
  } finally {
    if (componentActive && requestToken === trendRequestToken) {
      loading.value = false
    }
  }
}

async function searchTrends() {
  const hadSelectedSkills = skillNames.value.length > 0
  const candidateLoaded = await loadCandidateSkills({ autoSelect: !hadSelectedSkills })

  if (!componentActive) {
    return
  }

  if (!directionId.value) {
    return
  }

  // 候选技能来自技能排行接口，趋势查询是独立接口；只要用户已选技能，
  // 即使候选刷新失败也应继续按用户输入执行趋势查询（FRONTEND_SPEC 8.3 仍允许手动输入）。
  if (!candidateLoaded && !hadSelectedSkills) {
    return
  }

  await loadTrends()
}

onMounted(async () => {
  await dictionaries.loadDictionaries()

  if (componentActive) {
    initialized.value = true
  }
})

onBeforeUnmount(() => {
  componentActive = false
  candidateRequestToken += 1
  trendRequestToken += 1
})

watch([directionId, platformId, dateRange], () => {
  if (!componentActive || !initialized.value) {
    return
  }

  records.value = []
  error.value = null
  trendRequestToken += 1
  loading.value = false

  if (!isCompleteDateRange(dateRange.value)) {
    candidateRequestToken += 1
    candidateSkills.value = []
    optionLoading.value = false
    return
  }

  void loadCandidateSkills({ autoSelect: skillNames.value.length === 0, silent: true })
})

watch(
  skillNames,
  () => {
    if (!componentActive || !initialized.value) {
      return
    }

    records.value = []
    error.value = null
    trendRequestToken += 1
    loading.value = false
  },
  { deep: true, flush: 'sync' }
)
</script>

<template>
  <PageContainer title="技能趋势">
    <div class="filter-bar">
      <ElSelect
        v-model="directionId"
        placeholder="方向"
        class="filter-item"
        :loading="dictionaries.loading"
        :disabled="dictionaries.loading"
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
      >
        <ElOption
          v-for="platform in dictionaries.platforms"
          :key="platform.id"
          :label="platform.name"
          :value="platform.id"
        />
      </ElSelect>
      <ElSelect
        v-model="skillNames"
        multiple
        filterable
        allow-create
        default-first-option
        :multiple-limit="5"
        :loading="optionLoading || dictionaries.loading"
        :disabled="dictionaries.loading"
        placeholder="选择或输入技能，最多 5 个"
        class="filter-item-wide"
      >
        <ElOption
          v-for="item in candidateSkillOptions"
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
      />
      <ElButton
        type="primary"
        :loading="loading || optionLoading || dictionaries.loading"
        :disabled="dictionaries.loading"
        @click="searchTrends"
      >
        查询
      </ElButton>
    </div>

    <ApiErrorAlert :error="error || dictionaries.error" />

    <ElSkeleton v-if="loading" :rows="8" animated />
    <ElEmpty v-else-if="records.length === 0" description="当前范围内没有技能统计数据" />
    <div v-else class="content-grid">
      <EChartPanel :option="chartOption" />
      <div class="subsection">
        <h2 class="section-title">趋势明细</h2>
        <ElTable :data="trendRows" row-key="rowKey" empty-text="暂无趋势明细">
          <ElTableColumn label="日期" width="140">
            <template #default="{ row }">{{ formatDate(row.statDate) }}</template>
          </ElTableColumn>
          <ElTableColumn label="技能" min-width="180">
            <template #default="{ row }">
              <div>{{ formatEmpty(row.skillName) }}</div>
              <div
                v-if="formatNormalizedName(row.skillName, row.normalizedName)"
                class="table-subtext"
              >
                规范：{{ formatNormalizedName(row.skillName, row.normalizedName) }}
              </div>
            </template>
          </ElTableColumn>
          <ElTableColumn label="分类" width="130">
            <template #default="{ row }">{{ getSkillCategoryLabel(row.category) }}</template>
          </ElTableColumn>
          <ElTableColumn label="岗位数" width="120">
            <template #default="{ row }">{{ formatCount(row.jobCount) }}</template>
          </ElTableColumn>
          <ElTableColumn label="提及次数" width="120">
            <template #default="{ row }">{{ formatCount(row.mentionCount) }}</template>
          </ElTableColumn>
        </ElTable>
      </div>
    </div>
  </PageContainer>
</template>
