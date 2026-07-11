<script setup lang="ts">
import { onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { RouterLink } from 'vue-router'

import { JobService, type JobSummary } from '@/api/generated'
import { resolveApiError, unwrapData, type ApiFailure } from '@/api/client'
import ApiErrorAlert from '@/components/ApiErrorAlert.vue'
import PageContainer from '@/components/PageContainer.vue'
import { useDictionaryStore } from '@/stores/dictionaries'
import {
  formatDateTime,
  formatEmpty,
  formatJobSalary,
  isCompleteDateRange,
  normalizeDateRange,
  recentDateRange,
  toOptionalText
} from '@/utils/format'
import { getLastPageNo } from '@/utils/pagination'

const dictionaries = useDictionaryStore()
const loading = ref(false)
const error = ref<ApiFailure | null>(null)
const records = ref<JobSummary[]>([])
const total = ref(0)
const dateRange = ref<[string, string] | null>(recentDateRange())
const query = reactive({
  pageNo: 1,
  pageSize: 20,
  directionId: undefined as number | undefined,
  platformId: undefined as number | undefined,
  skillName: '',
  city: '',
  keyword: ''
})
let jobListRequestToken = 0
let componentActive = true

type JobListScope = {
  pageNo: number
  pageSize: number
  directionId: number | undefined
  platformId: number | undefined
  skillName: string | undefined
  city: string | undefined
  keyword: string | undefined
  startDate: string
  endDate: string
}

function getCurrentDateRange() {
  dateRange.value = normalizeDateRange(dateRange.value)
  return dateRange.value
}

function isCurrentJobListScope(scope: JobListScope) {
  if (
    query.pageNo !== scope.pageNo ||
    query.pageSize !== scope.pageSize ||
    query.directionId !== scope.directionId ||
    query.platformId !== scope.platformId ||
    toOptionalText(query.skillName) !== scope.skillName ||
    toOptionalText(query.city) !== scope.city ||
    toOptionalText(query.keyword) !== scope.keyword ||
    !isCompleteDateRange(dateRange.value)
  ) {
    return false
  }

  const [currentStartDate, currentEndDate] = dateRange.value

  return currentStartDate === scope.startDate && currentEndDate === scope.endDate
}

function invalidateJobResults() {
  if (!componentActive) {
    return
  }

  jobListRequestToken += 1
  records.value = []
  total.value = 0
  error.value = null
  loading.value = false
}

async function loadJobs() {
  if (!componentActive || dictionaries.loading) {
    return
  }

  const requestToken = ++jobListRequestToken
  error.value = null
  const dictionariesReady = await dictionaries.ensureDictionariesLoaded()

  if (!componentActive || requestToken !== jobListRequestToken || !dictionariesReady) {
    return
  }

  const [startDate, endDate] = getCurrentDateRange()
  const scope = {
    pageNo: query.pageNo,
    pageSize: query.pageSize,
    directionId: query.directionId,
    platformId: query.platformId,
    skillName: toOptionalText(query.skillName),
    city: toOptionalText(query.city),
    keyword: toOptionalText(query.keyword),
    startDate,
    endDate
  }
  const params = {
    pageNo: scope.pageNo,
    pageSize: scope.pageSize,
    directionId: scope.directionId,
    platformId: scope.platformId,
    skillName: scope.skillName,
    city: scope.city,
    keyword: scope.keyword,
    startDate,
    endDate
  }
  loading.value = true
  error.value = null

  try {
    const response = await JobService.pageJobs(params)

    if (
      !componentActive ||
      requestToken !== jobListRequestToken ||
      !isCurrentJobListScope(scope)
    ) {
      return
    }

    const page = unwrapData(response)
    const lastPageNo = getLastPageNo(page.total, params.pageSize)

    if (page.records.length === 0 && page.total > 0 && params.pageNo > lastPageNo) {
      query.pageNo = lastPageNo
      await loadJobs()
      return
    }

    records.value = page.records
    total.value = page.total
  } catch (currentError) {
    if (
      !componentActive ||
      requestToken !== jobListRequestToken ||
      !isCurrentJobListScope(scope)
    ) {
      return
    }

    error.value = resolveApiError(currentError)
  } finally {
    if (componentActive && requestToken === jobListRequestToken) {
      loading.value = false
    }
  }
}

function search() {
  query.pageNo = 1
  void loadJobs()
}

function handlePageSizeChange() {
  query.pageNo = 1
  void loadJobs()
}

function handleCurrentPageChange() {
  void loadJobs()
}

function getDetailUrl(row: JobSummary) {
  return toOptionalText(row.detailUrl)
}

onBeforeUnmount(() => {
  componentActive = false
  jobListRequestToken += 1
})

onMounted(async () => {
  await dictionaries.loadDictionaries()
  if (!componentActive || !dictionaries.loaded) {
    return
  }

  await loadJobs()
})
</script>

<template>
  <PageContainer title="岗位列表">
    <div class="filter-bar">
      <ElSelect
        v-model="query.directionId"
        clearable
        placeholder="方向"
        class="filter-item"
        :loading="dictionaries.loading"
        :disabled="dictionaries.loading"
        @change="invalidateJobResults"
      >
        <ElOption
          v-for="direction in dictionaries.directions"
          :key="direction.id"
          :label="direction.name"
          :value="direction.id"
        />
      </ElSelect>
      <ElSelect
        v-model="query.platformId"
        clearable
        placeholder="平台"
        class="filter-item"
        :loading="dictionaries.loading"
        :disabled="dictionaries.loading"
        @change="invalidateJobResults"
      >
        <ElOption
          v-for="platform in dictionaries.platforms"
          :key="platform.id"
          :label="platform.name"
          :value="platform.id"
        />
      </ElSelect>
      <ElInput
        v-model="query.skillName"
        clearable
        placeholder="技能"
        class="filter-item"
        @input="invalidateJobResults"
        @clear="invalidateJobResults"
      />
      <ElInput
        v-model="query.city"
        clearable
        placeholder="城市"
        class="filter-item"
        @input="invalidateJobResults"
        @clear="invalidateJobResults"
      />
      <ElInput
        v-model="query.keyword"
        clearable
        placeholder="关键词"
        class="filter-item"
        @input="invalidateJobResults"
        @clear="invalidateJobResults"
      />
      <ElDatePicker
        v-model="dateRange"
        type="daterange"
        value-format="YYYY-MM-DD"
        start-placeholder="开始日期"
        end-placeholder="结束日期"
        class="filter-item-wide"
        @change="invalidateJobResults"
      />
      <ElButton
        type="primary"
        :loading="loading || dictionaries.loading"
        :disabled="dictionaries.loading"
        @click="search"
      >
        查询
      </ElButton>
    </div>

    <ApiErrorAlert :error="error || dictionaries.error" />

    <ElTable :data="records" :loading="loading" empty-text="当前筛选条件下没有岗位数据">
      <ElTableColumn prop="id" label="ID" width="90" />
      <ElTableColumn label="岗位名称" min-width="220">
        <template #default="{ row }">
          <RouterLink :to="`/jobs/${row.id}`">{{ formatEmpty(row.title) }}</RouterLink>
        </template>
      </ElTableColumn>
      <ElTableColumn label="公司" min-width="180">
        <template #default="{ row }">{{ formatEmpty(row.companyName) }}</template>
      </ElTableColumn>
      <ElTableColumn label="平台" width="120">
        <template #default="{ row }">
          <div>{{ formatEmpty(row.platformName) }}</div>
          <div class="table-subtext">ID：{{ formatEmpty(row.platformId) }}</div>
        </template>
      </ElTableColumn>
      <ElTableColumn label="方向" width="130">
        <template #default="{ row }">
          <div>{{ formatEmpty(row.directionName) }}</div>
          <div class="table-subtext">ID：{{ formatEmpty(row.directionId) }}</div>
        </template>
      </ElTableColumn>
      <ElTableColumn label="城市" width="100">
        <template #default="{ row }">{{ formatEmpty(row.city) }}</template>
      </ElTableColumn>
      <ElTableColumn label="薪资" min-width="220">
        <template #default="{ row }">
          {{ formatJobSalary(row.salaryText, row.salaryMin, row.salaryMax) }}
        </template>
      </ElTableColumn>
      <ElTableColumn label="经验" width="130">
        <template #default="{ row }">{{ formatEmpty(row.experienceRequirement) }}</template>
      </ElTableColumn>
      <ElTableColumn label="学历" width="120">
        <template #default="{ row }">{{ formatEmpty(row.educationRequirement) }}</template>
      </ElTableColumn>
      <ElTableColumn label="最近采集" width="180">
        <template #default="{ row }">{{ formatDateTime(row.lastSeenAt) }}</template>
      </ElTableColumn>
      <ElTableColumn label="详情" width="90" fixed="right">
        <template #default="{ row }">
          <a v-if="getDetailUrl(row)" :href="getDetailUrl(row)" target="_blank" rel="noreferrer">
            打开
          </a>
          <span v-else>-</span>
        </template>
      </ElTableColumn>
    </ElTable>

    <ElPagination
      v-model:current-page="query.pageNo"
      v-model:page-size="query.pageSize"
      :total="total"
      :page-sizes="[10, 20, 50, 100]"
      layout="total, sizes, prev, pager, next, jumper"
      style="margin-top: 16px; justify-content: flex-end"
      @size-change="handlePageSizeChange"
      @current-change="handleCurrentPageChange"
    />
  </PageContainer>
</template>
