<script setup lang="ts">
import { ElMessage } from 'element-plus/es/components/message/index'
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'

import { LearningService, type LearningPlanItem } from '@/api/generated'
import { resolveApiError, unwrapData, type ApiFailure } from '@/api/client'
import ApiErrorAlert from '@/components/ApiErrorAlert.vue'
import PageContainer from '@/components/PageContainer.vue'
import StatusTag from '@/components/StatusTag.vue'
import { useDictionaryStore } from '@/stores/dictionaries'
import { getSkillLevelLabel } from '@/utils/constants'
import { formatDate, formatEmpty, formatNormalizedName } from '@/utils/format'

const dictionaries = useDictionaryStore()
const directionId = ref<number>()
const loading = ref(false)
const error = ref<ApiFailure | null>(null)
const records = ref<LearningPlanItem[]>([])
let planRequestToken = 0
let componentActive = true

type LearningPlanScope = {
  directionId: number
}

const weekGroups = computed(() => {
  const groups = new Map<number, LearningPlanItem[]>()

  records.value.forEach((item) => {
    const group = groups.get(item.weekNo) || []
    group.push(item)
    groups.set(item.weekNo, group)
  })

  return Array.from(groups.entries())
    .sort(([left], [right]) => left - right)
    .map(([weekNo, items]) => ({
      weekNo,
      items
    }))
})

function isCurrentPlanScope(scope: LearningPlanScope) {
  return directionId.value === scope.directionId
}

function invalidatePlanResults() {
  if (!componentActive) {
    return
  }

  planRequestToken += 1
  records.value = []
  error.value = null
  loading.value = false
}

async function loadPlan(options: { silent?: boolean } = {}) {
  if (!componentActive || dictionaries.loading) {
    return
  }

  const requestToken = ++planRequestToken
  error.value = null
  const dictionariesReady = await dictionaries.ensureDictionariesLoaded()

  if (!componentActive || requestToken !== planRequestToken || !dictionariesReady) {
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

  loading.value = true
  error.value = null
  const scope = {
    directionId: currentDirectionId
  }

  try {
    const response = await LearningService.listLearningPlan({
      directionId: scope.directionId
    })

    if (
      !componentActive ||
      requestToken !== planRequestToken ||
      !isCurrentPlanScope(scope)
    ) {
      return
    }

    records.value = unwrapData(response)
  } catch (currentError) {
    if (
      !componentActive ||
      requestToken !== planRequestToken ||
      !isCurrentPlanScope(scope)
    ) {
      return
    }

    error.value = resolveApiError(currentError)
  } finally {
    if (componentActive && requestToken === planRequestToken) {
      loading.value = false
    }
  }
}

onBeforeUnmount(() => {
  componentActive = false
  planRequestToken += 1
})

onMounted(async () => {
  await dictionaries.loadDictionaries()
})
</script>

<template>
  <PageContainer title="3个月学习路线">
    <div class="filter-bar">
      <ElSelect
        v-model="directionId"
        placeholder="方向"
        class="filter-item"
        :loading="dictionaries.loading"
        :disabled="dictionaries.loading"
        @change="invalidatePlanResults"
      >
        <ElOption
          v-for="direction in dictionaries.directions"
          :key="direction.id"
          :label="direction.name"
          :value="direction.id"
        />
      </ElSelect>
      <ElButton
        type="primary"
        :loading="loading || dictionaries.loading"
        :disabled="dictionaries.loading"
        @click="loadPlan()"
      >
        查询
      </ElButton>
    </div>

    <ApiErrorAlert :error="error || dictionaries.error" />

    <ElSkeleton v-if="loading" :rows="8" animated />
    <ElEmpty v-else-if="records.length === 0" description="暂无学习路线，请先生成学习推荐" />

    <div v-else class="content-grid">
      <div v-for="group in weekGroups" :key="group.weekNo" class="subsection">
        <h2 class="section-title">第 {{ group.weekNo }} 周</h2>
        <ElTable :data="group.items">
          <ElTableColumn label="计划ID" width="100">
            <template #default="{ row }">{{ formatEmpty(row.id) }}</template>
          </ElTableColumn>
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
          <ElTableColumn label="来源" width="180">
            <template #default="{ row }">
              <div>{{ formatEmpty(row.directionName) }}</div>
              <div class="table-subtext">方向ID：{{ formatEmpty(row.directionId) }}</div>
              <div class="table-subtext">推荐ID：{{ formatEmpty(row.recommendationId) }}</div>
            </template>
          </ElTableColumn>
          <ElTableColumn label="等级" width="240">
            <template #default="{ row }">
              {{ getSkillLevelLabel(row.currentLevel) }} -> {{ getSkillLevelLabel(row.targetLevel) }}
            </template>
          </ElTableColumn>
          <ElTableColumn label="学习目标" min-width="220" show-overflow-tooltip>
            <template #default="{ row }">{{ formatEmpty(row.learningGoal) }}</template>
          </ElTableColumn>
          <ElTableColumn label="实践任务" min-width="220" show-overflow-tooltip>
            <template #default="{ row }">{{ formatEmpty(row.practiceTask) }}</template>
          </ElTableColumn>
          <ElTableColumn label="验收方式" min-width="220" show-overflow-tooltip>
            <template #default="{ row }">{{ formatEmpty(row.acceptanceCriteria) }}</template>
          </ElTableColumn>
          <ElTableColumn label="状态" width="110">
            <template #default="{ row }">
              <StatusTag :status="row.status" kind="learning" />
            </template>
          </ElTableColumn>
          <ElTableColumn label="计划时间" width="220">
            <template #default="{ row }">
              {{ formatDate(row.plannedStartDate) }} - {{ formatDate(row.plannedEndDate) }}
            </template>
          </ElTableColumn>
        </ElTable>
      </div>
    </div>
  </PageContainer>
</template>
