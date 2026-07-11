<script setup lang="ts">
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'

import { JobService, type JobDetail } from '@/api/generated'
import { resolveApiError, unwrapData, type ApiFailure } from '@/api/client'
import ApiErrorAlert from '@/components/ApiErrorAlert.vue'
import PageContainer from '@/components/PageContainer.vue'
import { getSkillCategoryLabel } from '@/utils/constants'
import {
  formatDate,
  formatDateTime,
  formatEmpty,
  formatNormalizedName,
  formatJobSalary,
  formatPercent,
  toOptionalText
} from '@/utils/format'

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const error = ref<ApiFailure | null>(null)
const detail = ref<JobDetail | null>(null)
let detailRequestToken = 0
let componentActive = true
const jobId = computed(() => {
  const rawId = Array.isArray(route.params.id) ? route.params.id[0] : route.params.id
  const id = Number(rawId)

  return Number.isSafeInteger(id) && id > 0 ? id : null
})
const detailUrl = computed(() => toOptionalText(detail.value?.detailUrl))

async function loadDetail() {
  if (!componentActive) {
    return
  }

  const requestToken = ++detailRequestToken
  detail.value = null

  if (!jobId.value) {
    loading.value = false
    error.value = {
      code: 'VALIDATION_FAILED',
      message: '岗位 ID 无效'
    }
    return
  }

  const currentJobId = jobId.value
  loading.value = true
  error.value = null

  try {
    const response = await JobService.getJob({ id: currentJobId })

    if (!componentActive || requestToken !== detailRequestToken) {
      return
    }

    detail.value = unwrapData(response)
  } catch (currentError) {
    if (!componentActive || requestToken !== detailRequestToken) {
      return
    }

    error.value = resolveApiError(currentError)
  } finally {
    if (componentActive && requestToken === detailRequestToken) {
      loading.value = false
    }
  }
}

onBeforeUnmount(() => {
  componentActive = false
  detailRequestToken += 1
})

watch(
  () => route.params.id,
  () => {
    void loadDetail()
  },
  { immediate: true }
)
</script>

<template>
  <PageContainer title="岗位详情">
    <template #actions>
      <ElButton @click="router.push('/jobs')">返回列表</ElButton>
      <ElButton
        v-if="detailUrl"
        type="primary"
        tag="a"
        :href="detailUrl"
        target="_blank"
        rel="noreferrer"
      >
        打开详情
      </ElButton>
    </template>

    <ApiErrorAlert :error="error" />

    <ElSkeleton v-if="loading" :rows="10" animated />
    <ElEmpty v-else-if="!detail && !error" description="暂无岗位详情" />

    <div v-else-if="detail" class="content-grid">
      <div class="subsection">
        <h2 class="section-title">{{ formatEmpty(detail.title) }}</h2>
        <dl class="description-list">
          <dt>岗位ID</dt>
          <dd>{{ detail.id }}</dd>
          <dt>公司</dt>
          <dd>{{ formatEmpty(detail.companyName) }}</dd>
          <dt>平台</dt>
          <dd>
            <div>{{ formatEmpty(detail.platformName) }}</div>
            <div class="table-subtext">ID：{{ formatEmpty(detail.platformId) }}</div>
          </dd>
          <dt>方向</dt>
          <dd>
            <div>{{ formatEmpty(detail.directionName) }}</div>
            <div class="table-subtext">ID：{{ formatEmpty(detail.directionId) }}</div>
          </dd>
          <dt>城市</dt>
          <dd>{{ formatEmpty(detail.city) }}</dd>
          <dt>薪资</dt>
          <dd>{{ formatJobSalary(detail.salaryText, detail.salaryMin, detail.salaryMax) }}</dd>
          <dt>经验</dt>
          <dd>{{ formatEmpty(detail.experienceRequirement) }}</dd>
          <dt>学历</dt>
          <dd>{{ formatEmpty(detail.educationRequirement) }}</dd>
          <dt>最近采集</dt>
          <dd>{{ formatDateTime(detail.lastSeenAt) }}</dd>
        </dl>
      </div>

      <div class="subsection">
        <h2 class="section-title">原始描述</h2>
        <div class="pre-wrap">{{ formatEmpty(detail.latestSnapshot.rawDescription) }}</div>
      </div>

      <div class="subsection">
        <h2 class="section-title">技能提取结果</h2>
        <ElTable :data="detail.skills" empty-text="暂无技能提取结果">
          <ElTableColumn prop="id" label="ID" width="90" />
          <ElTableColumn label="技能" width="180">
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
          <ElTableColumn label="置信度" width="120">
            <template #default="{ row }">{{ formatPercent(row.confidence) }}</template>
          </ElTableColumn>
          <ElTableColumn label="证据句" min-width="260" show-overflow-tooltip>
            <template #default="{ row }">{{ formatEmpty(row.evidence) }}</template>
          </ElTableColumn>
          <ElTableColumn label="来源" width="120">
            <template #default="{ row }">{{ formatEmpty(row.source) }}</template>
          </ElTableColumn>
        </ElTable>
      </div>

      <div class="subsection">
        <h2 class="section-title">快照历史</h2>
        <ElTable :data="detail.snapshots" empty-text="暂无岗位快照">
          <ElTableColumn prop="id" label="ID" width="90" />
          <ElTableColumn label="快照日期" width="140">
            <template #default="{ row }">{{ formatDate(row.snapshotDate) }}</template>
          </ElTableColumn>
          <ElTableColumn label="原始标题" min-width="220" show-overflow-tooltip>
            <template #default="{ row }">{{ formatEmpty(row.rawTitle) }}</template>
          </ElTableColumn>
          <ElTableColumn label="原始描述" min-width="260" show-overflow-tooltip>
            <template #default="{ row }">{{ formatEmpty(row.rawDescription) }}</template>
          </ElTableColumn>
          <ElTableColumn label="创建时间" width="180">
            <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
          </ElTableColumn>
        </ElTable>
      </div>
    </div>
  </PageContainer>
</template>
