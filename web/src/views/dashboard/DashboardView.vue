<script setup lang="ts">
import type { EChartsOption } from 'echarts'
import { ElMessage } from 'element-plus/es/components/message/index'
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'

import {
  CollectionTaskService,
  DashboardService,
  LearningService,
  type DashboardOverview,
  type DirectionComparisonItem,
  type PlatformComparisonItem
} from '@/api/generated'
import { resolveApiError, unwrapData, type ApiFailure } from '@/api/client'
import ApiErrorAlert from '@/components/ApiErrorAlert.vue'
import EChartPanel from '@/components/EChartPanel.vue'
import PageContainer from '@/components/PageContainer.vue'
import StatusTag from '@/components/StatusTag.vue'
import { useDictionaryStore } from '@/stores/dictionaries'
import { getSkillCategoryLabel } from '@/utils/constants'
import {
  formatCount,
  formatEmpty,
  formatMoney,
  formatNormalizedName,
  formatPercent,
  formatSalaryRange,
  formatTextList,
  isCompleteDateRange,
  normalizeDateRange,
  recentDateRange
} from '@/utils/format'

const dictionaries = useDictionaryStore()
const router = useRouter()
const dateRange = ref<[string, string] | null>(recentDateRange())
const directionId = ref<number>()
const loading = ref(false)
const collectionLoading = ref(false)
const recommendationLoading = ref(false)
const collectionReadinessBlocked = ref(false)
const error = ref<ApiFailure | null>(null)
const overview = ref<DashboardOverview | null>(null)
const platformComparison = ref<PlatformComparisonItem[]>([])
const directionComparison = ref<DirectionComparisonItem[]>([])
let dashboardRequestToken = 0
let recommendationRequestToken = 0
let collectionRequestToken = 0
let componentActive = true

type DashboardScope = {
  directionId: number | undefined
  startDate: string
  endDate: string
}

// 真实数据下类目可能很多、名称很长；超过该阈值时启用横向 dataZoom 滚动，
// 避免所有类目挤在半屏宽度内导致柱体过细、轴标签重叠或被裁切。
const CATEGORY_SCROLL_THRESHOLD = 8

type ComparisonSeries = {
  name: string
  values: number[]
  color: string
}

function buildComparisonChartOption(
  categories: string[],
  series: ComparisonSeries[]
): EChartsOption {
  const scrollable = categories.length > CATEGORY_SCROLL_THRESHOLD
  const endPercent = scrollable
    ? Math.min(100, Math.max(1, Math.round((CATEGORY_SCROLL_THRESHOLD / categories.length) * 100)))
    : 100

  return {
    tooltip: { trigger: 'axis' },
    legend: { top: 0 },
    grid: { top: 42, right: 20, bottom: scrollable ? 84 : 72, left: 48 },
    xAxis: {
      type: 'category',
      data: categories,
      axisLabel: {
        interval: 0,
        rotate: 45,
        width: 96,
        overflow: 'truncate'
      }
    },
    yAxis: { type: 'value' },
    dataZoom: scrollable
      ? [
          { type: 'inside', start: 0, end: endPercent },
          { type: 'slider', start: 0, end: endPercent, bottom: 8, height: 16 }
        ]
      : undefined,
    series: series.map((item) => ({
      name: item.name,
      type: 'bar',
      data: item.values,
      itemStyle: { color: item.color }
    }))
  }
}

const platformChartOption = computed<EChartsOption>(() =>
  buildComparisonChartOption(
    platformComparison.value.map((item) => item.platformName),
    [
      {
        name: '岗位数',
        values: platformComparison.value.map((item) => item.jobCount),
        color: '#2563eb'
      },
      {
        name: '技能数',
        values: platformComparison.value.map((item) => item.skillCount),
        color: '#0f766e'
      }
    ]
  )
)

const directionChartOption = computed<EChartsOption>(() =>
  buildComparisonChartOption(
    directionComparison.value.map((item) => item.directionName),
    [
      {
        name: '岗位数',
        values: directionComparison.value.map((item) => item.jobCount),
        color: '#7c3aed'
      },
      {
        name: '技能数',
        values: directionComparison.value.map((item) => item.skillCount),
        color: '#d97706'
      }
    ]
  )
)

function getCurrentDateRange() {
  dateRange.value = normalizeDateRange(dateRange.value)
  return dateRange.value
}

function isCurrentDashboardScope(scope: DashboardScope) {
  if (directionId.value !== scope.directionId || !isCompleteDateRange(dateRange.value)) {
    return false
  }

  const [currentStartDate, currentEndDate] = dateRange.value

  return currentStartDate === scope.startDate && currentEndDate === scope.endDate
}

function invalidateDashboardResults() {
  if (!componentActive) {
    return
  }

  dashboardRequestToken += 1
  overview.value = null
  platformComparison.value = []
  directionComparison.value = []
  error.value = null
  collectionReadinessBlocked.value = false
  loading.value = false
}

async function loadDashboard() {
  if (!componentActive || dictionaries.loading) {
    return
  }

  const requestToken = ++dashboardRequestToken
  error.value = null
  const dictionariesReady = await dictionaries.ensureDictionariesLoaded()

  if (!componentActive || requestToken !== dashboardRequestToken || !dictionariesReady) {
    return
  }

  const [startDate, endDate] = getCurrentDateRange()
  const currentDirectionId = directionId.value
  const scope = {
    directionId: currentDirectionId,
    startDate,
    endDate
  }
  loading.value = true
  error.value = null

  try {
    const [overviewResponse, platformResponse, directionResponse] = await Promise.all([
      DashboardService.getDashboardOverview({
        directionId: currentDirectionId,
        startDate,
        endDate
      }),
      DashboardService.listPlatformComparison({
        directionId: currentDirectionId,
        startDate,
        endDate
      }),
      DashboardService.listDirectionComparison({
        startDate,
        endDate
      })
    ])

    if (
      !componentActive ||
      requestToken !== dashboardRequestToken ||
      !isCurrentDashboardScope(scope)
    ) {
      return
    }

    overview.value = unwrapData(overviewResponse)
    platformComparison.value = unwrapData(platformResponse)
    directionComparison.value = unwrapData(directionResponse)
  } catch (currentError) {
    if (
      !componentActive ||
      requestToken !== dashboardRequestToken ||
      !isCurrentDashboardScope(scope)
    ) {
      return
    }

    error.value = resolveApiError(currentError)
  } finally {
    if (componentActive && requestToken === dashboardRequestToken) {
      loading.value = false
    }
  }
}

async function generateRecommendations() {
  if (!componentActive || recommendationLoading.value || dictionaries.loading) {
    return
  }

  const requestToken = ++recommendationRequestToken
  error.value = null
  collectionReadinessBlocked.value = false
  const dictionariesReady = await dictionaries.ensureDictionariesLoaded()

  if (!componentActive || requestToken !== recommendationRequestToken || !dictionariesReady) {
    return
  }

  const [startDate, endDate] = getCurrentDateRange()
  const currentDirectionId = directionId.value

  if (!currentDirectionId) {
    ElMessage.warning('请选择方向')
    return
  }

  const scope = {
    directionId: currentDirectionId,
    startDate,
    endDate
  }
  recommendationLoading.value = true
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
      requestToken !== recommendationRequestToken ||
      !isCurrentDashboardScope(scope)
    ) {
      return
    }

    const generatedItems = unwrapData(response)
    if (generatedItems.length === 0) {
      ElMessage.warning('当前范围内没有技能统计数据，未生成学习推荐')
    } else {
      ElMessage.success('学习推荐已生成')
    }
    await loadDashboard()
  } catch (currentError) {
    if (
      !componentActive ||
      requestToken !== recommendationRequestToken ||
      !isCurrentDashboardScope(scope)
    ) {
      return
    }

    error.value = resolveApiError(currentError)
  } finally {
    if (componentActive && requestToken === recommendationRequestToken) {
      recommendationLoading.value = false
    }
  }
}

async function quickStartCollectionTask() {
  if (!componentActive || collectionLoading.value) {
    return
  }

  const requestToken = ++collectionRequestToken
  collectionLoading.value = true
  error.value = null
  collectionReadinessBlocked.value = false

  try {
    const readiness = unwrapData(await CollectionTaskService.getCollectionReadiness())

    if (!componentActive || requestToken !== collectionRequestToken) {
      return
    }

    if (!readiness.canStartTask) {
      const reason = readiness.blockingReasons
        .map((item) => item.trim())
        .filter(Boolean)
        .join('；') || '采集环境未就绪'

      collectionReadinessBlocked.value = true
      error.value = {
        code: 'VALIDATION_FAILED',
        message: `一键采集未就绪：${reason}`
      }
      return
    }

    const response = await CollectionTaskService.quickStartCollectionTask({})

    if (!componentActive || requestToken !== collectionRequestToken) {
      return
    }

    const createdTask = unwrapData(response)
    ElMessage.success('一键全范围采集任务已创建')
    await router.push({
      path: '/collection/tasks',
      query: {
        taskId: String(createdTask.id)
      }
    })
  } catch (currentError) {
    if (!componentActive || requestToken !== collectionRequestToken) {
      return
    }

    const failure = resolveApiError(currentError)
    error.value = failure
    collectionReadinessBlocked.value = failure.code === 'VALIDATION_FAILED'
  } finally {
    if (componentActive && requestToken === collectionRequestToken) {
      collectionLoading.value = false
    }
  }
}

function openCollectionReadiness() {
  if (!componentActive || collectionLoading.value) {
    return
  }

  void router.push('/collection/tasks')
}

onBeforeUnmount(() => {
  componentActive = false
  dashboardRequestToken += 1
  recommendationRequestToken += 1
  collectionRequestToken += 1
})

onMounted(async () => {
  await dictionaries.loadDictionaries()
  if (!componentActive || !dictionaries.loaded) {
    return
  }

  await loadDashboard()
})
</script>

<template>
  <PageContainer title="市场总览">
    <template #actions>
      <ElButton
        :loading="collectionLoading"
        @click="quickStartCollectionTask"
      >
        一键采集
      </ElButton>
      <ElButton
        type="primary"
        :loading="recommendationLoading || dictionaries.loading"
        :disabled="dictionaries.loading"
        @click="generateRecommendations"
      >
        生成学习推荐
      </ElButton>
    </template>

    <div class="filter-bar">
      <ElSelect
        v-model="directionId"
        clearable
        placeholder="全部方向"
        class="filter-item"
        :loading="dictionaries.loading"
        :disabled="dictionaries.loading"
        @change="invalidateDashboardResults"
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
        @change="invalidateDashboardResults"
      />
      <ElButton
        type="primary"
        :loading="loading || dictionaries.loading"
        :disabled="dictionaries.loading"
        @click="loadDashboard"
      >
        查询
      </ElButton>
    </div>

    <ApiErrorAlert :error="error || dictionaries.error" />

    <div v-if="collectionReadinessBlocked" class="collection-readiness-guidance">
      <span>请先处理逐平台采集配置，再返回看板开始一键采集。</span>
      <ElButton type="warning" plain @click="openCollectionReadiness">
        查看采集就绪状态
      </ElButton>
    </div>

    <ElSkeleton v-if="loading" :rows="8" animated />

    <template v-else>
      <div class="metric-grid">
        <div class="metric-item">
          <div class="metric-label">今日采集岗位数</div>
          <div class="metric-value">{{ formatCount(overview?.todayJobCount) }}</div>
        </div>
        <div class="metric-item">
          <div class="metric-label">今日新增快照数</div>
          <div class="metric-value">{{ formatCount(overview?.todaySnapshotCount) }}</div>
        </div>
        <div class="metric-item">
          <div class="metric-label">技能总数</div>
          <div class="metric-value">{{ formatCount(overview?.skillCount) }}</div>
        </div>
        <div class="metric-item">
          <div class="metric-label">高优先级学习项</div>
          <div class="metric-value">{{ formatCount(overview?.highPriorityRecommendationCount) }}</div>
        </div>
        <div class="metric-item">
          <div class="metric-label">最近一次采集状态</div>
          <div class="metric-value">
            <StatusTag v-if="overview?.latestTaskStatus" :status="overview.latestTaskStatus" />
            <span v-else>-</span>
          </div>
        </div>
      </div>

      <div class="content-grid two-columns" style="margin-top: 16px">
        <div class="subsection">
          <h2 class="section-title">方向对比</h2>
          <ElEmpty v-if="directionComparison.length === 0" description="当前范围内没有方向对比数据" />
          <template v-else>
            <EChartPanel :option="directionChartOption" :height="360" />
            <ElTable
              :data="directionComparison"
              empty-text="当前范围内没有方向对比数据"
              style="margin-top: 12px"
            >
              <ElTableColumn prop="directionId" label="方向ID" width="100" />
              <ElTableColumn prop="directionName" label="方向" min-width="140" />
              <ElTableColumn label="岗位数" width="120">
                <template #default="{ row }">{{ formatCount(row.jobCount) }}</template>
              </ElTableColumn>
              <ElTableColumn label="技能数" width="120">
                <template #default="{ row }">{{ formatCount(row.skillCount) }}</template>
              </ElTableColumn>
              <ElTableColumn label="平均月薪上限" width="150">
                <template #default="{ row }">{{ formatMoney(row.avgSalaryMax) }}</template>
              </ElTableColumn>
              <ElTableColumn label="热门技能" min-width="180" show-overflow-tooltip>
                <template #default="{ row }">{{ formatTextList(row.topSkillNames) }}</template>
              </ElTableColumn>
            </ElTable>
          </template>
        </div>
        <div class="subsection">
          <h2 class="section-title">平台对比</h2>
          <ElEmpty v-if="platformComparison.length === 0" description="当前范围内没有平台对比数据" />
          <template v-else>
            <EChartPanel :option="platformChartOption" :height="360" />
            <ElTable
              :data="platformComparison"
              empty-text="当前范围内没有平台对比数据"
              style="margin-top: 12px"
            >
              <ElTableColumn prop="platformId" label="平台ID" width="100" />
              <ElTableColumn prop="platformName" label="平台" min-width="140" />
              <ElTableColumn label="岗位数" width="120">
                <template #default="{ row }">{{ formatCount(row.jobCount) }}</template>
              </ElTableColumn>
              <ElTableColumn label="技能数" width="120">
                <template #default="{ row }">{{ formatCount(row.skillCount) }}</template>
              </ElTableColumn>
              <ElTableColumn label="平均月薪上限" width="150">
                <template #default="{ row }">{{ formatMoney(row.avgSalaryMax) }}</template>
              </ElTableColumn>
            </ElTable>
          </template>
        </div>
      </div>

      <div class="subsection" style="margin-top: 16px">
        <h2 class="section-title">技能热度 Top 10</h2>
        <ElTable :data="overview?.topSkills || []" empty-text="当前范围内没有技能统计数据">
          <ElTableColumn prop="rankNo" label="排名" width="80" />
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
      </div>
    </template>
  </PageContainer>
</template>

<style scoped>
.collection-readiness-guidance {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 16px;
  padding: 10px 12px;
  border-left: 4px solid #e6a23c;
  background: #fdf6ec;
  color: #606266;
  font-size: 13px;
  line-height: 1.6;
}

@media (max-width: 700px) {
  .collection-readiness-guidance {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
