<script setup lang="ts">
import { ElMessage } from 'element-plus/es/components/message/index'
import { ElMessageBox } from 'element-plus/es/components/message-box/index'
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'

import {
  CollectionTaskService,
  type CollectionMode,
  type CollectionReadiness,
  type CollectionTaskDetail,
  type CollectionTaskSummary,
  type TaskStatus
} from '@/api/generated'
import { resolveApiError, unwrapData, type ApiFailure } from '@/api/client'
import ApiErrorAlert from '@/components/ApiErrorAlert.vue'
import PageContainer from '@/components/PageContainer.vue'
import StatusTag from '@/components/StatusTag.vue'
import { getFailureTypeLabel, getTriggerTypeLabel, taskStatusOptions } from '@/utils/constants'
import {
  formatCount,
  formatDate,
  formatDateTime,
  formatEmpty,
  isCompleteDateRange,
  normalizeDateRange,
  recentDateRange
} from '@/utils/format'
import { getLastPageNo } from '@/utils/pagination'

const route = useRoute()
const router = useRouter()
const loading = ref(false)
const createLoading = ref(false)
const readinessLoading = ref(false)
const resumeLoadingIds = ref<Set<number>>(new Set())
const cancelConfirmingIds = ref<Set<number>>(new Set())
const cancelLoadingIds = ref<Set<number>>(new Set())
const detailLoading = ref(false)
const error = ref<ApiFailure | null>(null)
const readinessError = ref<ApiFailure | null>(null)
const readiness = ref<CollectionReadiness | null>(null)
const records = ref<CollectionTaskSummary[]>([])
const total = ref(0)
const selectedTask = ref<CollectionTaskDetail | null>(null)
const detailVisible = ref(false)
const dateRange = ref<[string, string] | null>(recentDateRange())
const openedRouteTaskId = ref<number | null>(null)
const query = reactive({
  pageNo: 1,
  pageSize: 20,
  status: undefined as TaskStatus | undefined
})
let taskListRequestToken = 0
let detailRequestToken = 0
let createTaskRequestToken = 0
let readinessRequestToken = 0
let componentActive = true

type CollectionTaskListScope = {
  pageNo: number
  pageSize: number
  status: TaskStatus | undefined
  startDate: string
  endDate: string
}

function canResume(status: TaskStatus) {
  return status === 'WAITING_MANUAL' || status === 'PARTIAL_SUCCESS'
}

function canCancel(status: TaskStatus) {
  return status === 'PENDING' || status === 'RUNNING' || status === 'WAITING_MANUAL'
}

function hasTaskId(ids: Set<number>, id: number) {
  return ids.has(id)
}

function addTaskId(ids: typeof resumeLoadingIds, id: number) {
  const nextIds = new Set(ids.value)
  nextIds.add(id)
  ids.value = nextIds
}

function removeTaskId(ids: typeof resumeLoadingIds, id: number) {
  const nextIds = new Set(ids.value)
  nextIds.delete(id)
  ids.value = nextIds
}

function clearTaskActionIds() {
  resumeLoadingIds.value = new Set()
  cancelConfirmingIds.value = new Set()
  cancelLoadingIds.value = new Set()
}

function isResumeLoading(id: number) {
  return hasTaskId(resumeLoadingIds.value, id)
}

function isCancelLoading(id: number) {
  return hasTaskId(cancelConfirmingIds.value, id) || hasTaskId(cancelLoadingIds.value, id)
}

function isTaskActionLoading(id: number) {
  return isResumeLoading(id) || isCancelLoading(id)
}

const readinessStatusType = computed(() => {
  if (readinessError.value) {
    return 'danger'
  }
  if (!readiness.value) {
    return 'info'
  }
  if (!readiness.value.canStartTask) {
    return readiness.value.canCreateTask ? 'warning' : 'danger'
  }
  return 'success'
})

const readinessStatusText = computed(() => {
  if (readinessError.value) {
    return '就绪检查失败'
  }
  if (!readiness.value) {
    return '检查中'
  }
  if (!readiness.value.canStartTask) {
    return readiness.value.canCreateTask ? '仅高级定向任务可用' : '暂不能创建任务'
  }
  return '配置预检通过'
})

const quickStartDisabled = computed(() => {
  return readinessLoading.value || !readiness.value || !readiness.value.canStartTask
})

async function loadReadiness() {
  if (!componentActive) {
    return
  }

  const requestToken = ++readinessRequestToken
  readinessLoading.value = true
  readinessError.value = null
  readiness.value = null

  try {
    const response = await CollectionTaskService.getCollectionReadiness()

    if (!componentActive || requestToken !== readinessRequestToken) {
      return
    }

    readiness.value = unwrapData(response)
  } catch (currentError) {
    if (!componentActive || requestToken !== readinessRequestToken) {
      return
    }

    readinessError.value = resolveApiError(currentError)
  } finally {
    if (componentActive && requestToken === readinessRequestToken) {
      readinessLoading.value = false
    }
  }
}

function getCurrentDateRange() {
  dateRange.value = normalizeDateRange(dateRange.value)
  return dateRange.value
}

function getCollectionModeLabel(mode: CollectionMode) {
  return mode === 'EXTERNAL_WORKER' ? '本地外部 worker' : '授权浏览器'
}

function isCurrentTaskListScope(scope: CollectionTaskListScope) {
  if (
    query.pageNo !== scope.pageNo ||
    query.pageSize !== scope.pageSize ||
    query.status !== scope.status ||
    !isCompleteDateRange(dateRange.value)
  ) {
    return false
  }

  const [currentStartDate, currentEndDate] = dateRange.value

  return currentStartDate === scope.startDate && currentEndDate === scope.endDate
}

function invalidateTaskListResults() {
  if (!componentActive) {
    return
  }

  taskListRequestToken += 1
  records.value = []
  total.value = 0
  error.value = null
  loading.value = false
}

function getRouteTaskId() {
  const rawTaskId = Array.isArray(route.query.taskId) ? route.query.taskId[0] : route.query.taskId
  if (rawTaskId === undefined) {
    return null
  }

  const taskId = Number(String(rawTaskId ?? '').trim())

  if (!Number.isSafeInteger(taskId) || taskId <= 0) {
    return 'invalid'
  }

  return taskId
}

function buildQueryWithoutTaskId() {
  const nextQuery = { ...route.query }
  delete nextQuery.taskId
  return nextQuery
}

async function loadTasks() {
  if (!componentActive) {
    return
  }

  const [startDate, endDate] = getCurrentDateRange()
  const requestToken = ++taskListRequestToken
  const scope = {
    pageNo: query.pageNo,
    pageSize: query.pageSize,
    status: query.status,
    startDate,
    endDate
  }
  const params = {
    pageNo: scope.pageNo,
    pageSize: scope.pageSize,
    status: scope.status,
    startDate: scope.startDate,
    endDate: scope.endDate
  }
  loading.value = true
  error.value = null

  try {
    const response = await CollectionTaskService.pageCollectionTasks(params)

    if (
      !componentActive ||
      requestToken !== taskListRequestToken ||
      !isCurrentTaskListScope(scope)
    ) {
      return
    }

    const page = unwrapData(response)
    const lastPageNo = getLastPageNo(page.total, params.pageSize)

    if (page.records.length === 0 && page.total > 0 && params.pageNo > lastPageNo) {
      query.pageNo = lastPageNo
      await loadTasks()
      return
    }

    records.value = page.records
    total.value = page.total
  } catch (currentError) {
    if (
      !componentActive ||
      requestToken !== taskListRequestToken ||
      !isCurrentTaskListScope(scope)
    ) {
      return
    }

    error.value = resolveApiError(currentError)
  } finally {
    if (componentActive && requestToken === taskListRequestToken) {
      loading.value = false
    }
  }
}

function search() {
  query.pageNo = 1
  void loadTasks()
}

function handlePageSizeChange() {
  query.pageNo = 1
  void loadTasks()
}

function handleCurrentPageChange() {
  void loadTasks()
}

function invalidateDetailRequest() {
  detailRequestToken += 1
  detailLoading.value = false
}

function updateCurrentDetail(task: CollectionTaskDetail) {
  if (detailVisible.value && selectedTask.value?.id === task.id) {
    selectedTask.value = task
  }
}

async function createTask() {
  if (!componentActive || createLoading.value || quickStartDisabled.value) {
    return
  }

  const requestToken = ++createTaskRequestToken
  createLoading.value = true
  error.value = null

  try {
    const response = await CollectionTaskService.quickStartCollectionTask({})

    if (!componentActive || requestToken !== createTaskRequestToken) {
      return
    }

    const createdTask = unwrapData(response)
    invalidateDetailRequest()
    selectedTask.value = createdTask
    openedRouteTaskId.value = createdTask.id
    detailVisible.value = true
    await router.replace({
      path: route.path,
      query: {
        ...route.query,
        taskId: String(createdTask.id)
      }
    })

    if (!componentActive || requestToken !== createTaskRequestToken) {
      return
    }

    ElMessage.success('一键全范围采集任务已创建')
    await Promise.all([loadTasks(), loadReadiness()])
  } catch (currentError) {
    if (!componentActive || requestToken !== createTaskRequestToken) {
      return
    }

    error.value = resolveApiError(currentError)
  } finally {
    if (componentActive && requestToken === createTaskRequestToken) {
      createLoading.value = false
    }
  }
}

async function openDetail(id: number, syncRoute = true) {
  if (!componentActive) {
    return
  }

  const requestToken = ++detailRequestToken
  detailVisible.value = true
  detailLoading.value = true
  error.value = null

  try {
    const response = await CollectionTaskService.getCollectionTask({ id })

    if (!componentActive || requestToken !== detailRequestToken) {
      return
    }

    selectedTask.value = unwrapData(response)
    openedRouteTaskId.value = id

    if (syncRoute && route.query.taskId !== String(id)) {
      await router.replace({
        path: route.path,
        query: {
          ...route.query,
          taskId: String(id)
        }
      })
    }
  } catch (currentError) {
    if (!componentActive || requestToken !== detailRequestToken) {
      return
    }

    error.value = resolveApiError(currentError)
    detailVisible.value = false
    selectedTask.value = null
  } finally {
    if (componentActive && requestToken === detailRequestToken) {
      detailLoading.value = false
    }
  }
}

async function openRouteDetail() {
  if (!componentActive) {
    return
  }

  const taskId = getRouteTaskId()

  if (taskId === null) {
    if (detailVisible.value || selectedTask.value || openedRouteTaskId.value || detailLoading.value) {
      invalidateDetailRequest()
      selectedTask.value = null
      openedRouteTaskId.value = null
      detailVisible.value = false
    }

    if (error.value?.code === 'VALIDATION_FAILED' && error.value.message === '采集任务 ID 无效') {
      error.value = null
    }
    return
  }

  if (taskId === 'invalid') {
    invalidateDetailRequest()
    selectedTask.value = null
    openedRouteTaskId.value = null
    detailVisible.value = false
    error.value = {
      code: 'VALIDATION_FAILED',
      message: '采集任务 ID 无效'
    }
    return
  }

  if (taskId === openedRouteTaskId.value) {
    return
  }

  await openDetail(taskId, false)
}

async function closeDetail() {
  if (!componentActive) {
    return
  }

  invalidateDetailRequest()
  selectedTask.value = null
  openedRouteTaskId.value = null

  if (route.query.taskId) {
    await router.replace({
      path: route.path,
      query: buildQueryWithoutTaskId()
    })
  }
}

async function resumeTask(id: number) {
  if (!componentActive || isTaskActionLoading(id)) {
    return
  }

  addTaskId(resumeLoadingIds, id)
  error.value = null

  try {
    const response = await CollectionTaskService.resumeCollectionTask({ id })

    if (!componentActive) {
      return
    }

    updateCurrentDetail(unwrapData(response))
    ElMessage.success('采集任务已继续')
    await loadTasks()
  } catch (currentError) {
    if (!componentActive) {
      return
    }

    error.value = resolveApiError(currentError)
  } finally {
    if (componentActive) {
      removeTaskId(resumeLoadingIds, id)
    }
  }
}

async function cancelTask(id: number) {
  if (!componentActive || isTaskActionLoading(id)) {
    return
  }

  addTaskId(cancelConfirmingIds, id)
  try {
    const confirmed = await ElMessageBox.confirm('确认取消该采集任务？', '取消任务', {
      type: 'warning',
      confirmButtonText: '确认',
      cancelButtonText: '返回'
    })
      .then(() => true)
      .catch(() => false)

    if (!confirmed) {
      return
    }

    if (!componentActive) {
      return
    }

    addTaskId(cancelLoadingIds, id)
    error.value = null

    try {
      const response = await CollectionTaskService.cancelCollectionTask({ id })

      if (!componentActive) {
        return
      }

      updateCurrentDetail(unwrapData(response))
      ElMessage.success('采集任务已取消')
      await loadTasks()
    } catch (currentError) {
      if (!componentActive) {
        return
      }

      error.value = resolveApiError(currentError)
    } finally {
      if (componentActive) {
        removeTaskId(cancelLoadingIds, id)
      }
    }
  } finally {
    if (componentActive) {
      removeTaskId(cancelConfirmingIds, id)
    }
  }
}

onBeforeUnmount(() => {
  componentActive = false
  taskListRequestToken += 1
  detailRequestToken += 1
  createTaskRequestToken += 1
  readinessRequestToken += 1
  clearTaskActionIds()
})

onMounted(async () => {
  await Promise.all([loadReadiness(), loadTasks()])
  if (!componentActive) {
    return
  }

  await openRouteDetail()
})

watch(
  () => route.query.taskId,
  () => {
    void openRouteDetail()
  }
)
</script>

<template>
  <PageContainer title="采集任务">
    <template #actions>
      <ElButton
        type="primary"
        :loading="createLoading"
        :disabled="quickStartDisabled"
        @click="createTask"
      >
        一键全范围采集
      </ElButton>
      <ElButton :loading="readinessLoading" :disabled="createLoading" @click="loadReadiness">
        刷新就绪状态
      </ElButton>
    </template>

    <section v-loading="readinessLoading" class="readiness-panel">
      <div class="readiness-heading">
        <div>
          <h2>一键采集配置预检</h2>
          <p>后端按全部启用平台、方向和搜索条件检查静态配置；登录态、验证码、网络和页面访问状态仍在任务执行时确认。</p>
        </div>
        <ElTag :type="readinessStatusType">{{ readinessStatusText }}</ElTag>
      </div>

      <ApiErrorAlert :error="readinessError" />

      <div v-if="readiness" class="readiness-content">
        <div class="readiness-metrics">
          <div class="readiness-metric">
            <span>启用平台</span>
            <strong>{{ formatCount(readiness.enabledPlatformCount) }}</strong>
          </div>
          <div class="readiness-metric">
            <span>启用方向</span>
            <strong>{{ formatCount(readiness.enabledDirectionCount) }}</strong>
          </div>
          <div class="readiness-metric">
            <span>搜索条件</span>
            <strong>{{ formatCount(readiness.enabledSearchConditionCount) }}</strong>
          </div>
          <div class="readiness-metric">
            <span>计划明细</span>
            <strong>{{ formatCount(readiness.plannedRunCount) }}</strong>
          </div>
          <div class="readiness-metric">
            <span>单条上限</span>
            <strong>{{ formatCount(readiness.defaultTargetLimit) }}</strong>
          </div>
        </div>

        <div class="readiness-detail-grid">
          <div>
            <h3>采集环境</h3>
            <dl class="readiness-facts">
              <dt>授权浏览器采集</dt>
              <dd>{{ readiness.realCollectionEnabled ? '已开启' : '未开启' }}</dd>
              <dt>高级定向任务</dt>
              <dd>{{ readiness.canCreateTask ? '最低条件已满足' : '最低条件不足' }}</dd>
              <dt>浏览器目录</dt>
              <dd>{{ formatEmpty(readiness.browserUserDataDir) }}</dd>
              <dt>目录状态</dt>
              <dd>
                {{ readiness.browserUserDataDirConfigured ? '已填写' : '未填写' }} /
                {{ readiness.browserUserDataDirExists ? '存在' : '不存在' }} /
                {{ readiness.browserUserDataDirReadable ? '可读' : '不可读' }}
              </dd>
              <dt>窗口运行</dt>
              <dd>{{ readiness.browserWindowVisible ? '显示窗口' : '后台无窗口' }}</dd>
              <dt>BOSS worker</dt>
              <dd>{{ readiness.bossExternalCollectorEnabled ? '已启用' : '未启用' }}</dd>
              <dt>worker 命令</dt>
              <dd>{{ readiness.bossExternalCollectorCommandConfigured ? '已配置' : '未配置' }}</dd>
              <dt>命令检查</dt>
              <dd>{{ readiness.bossExternalCollectorCommandAvailable ? '通过静态检查' : '未通过静态检查' }}</dd>
              <dt>检查说明</dt>
              <dd>{{ formatEmpty(readiness.bossExternalCollectorCommandCheckMessage) }}</dd>
            </dl>
          </div>

          <div>
            <h3>范围预览</h3>
            <p class="muted-text">平台：{{ readiness.platformNames.length > 0 ? readiness.platformNames.join('、') : '-' }}</p>
            <p class="muted-text">方向：{{ readiness.directionNames.length > 0 ? readiness.directionNames.join('、') : '-' }}</p>
          </div>
        </div>

        <div class="platform-readiness">
          <h3>逐平台配置预检</h3>
          <ElTable :data="readiness.platformReadiness" size="small" empty-text="暂无启用平台">
            <ElTableColumn label="平台" min-width="160">
              <template #default="{ row }">
                <div>{{ formatEmpty(row.platformName) }}</div>
                <div class="table-subtext">
                  {{ formatEmpty(row.platformCode) }} / ID：{{ formatEmpty(row.platformId) }}
                </div>
              </template>
            </ElTableColumn>
            <ElTableColumn label="采集模式" min-width="170">
              <template #default="{ row }">{{ getCollectionModeLabel(row.collectionMode) }}</template>
            </ElTableColumn>
            <ElTableColumn label="状态" width="110">
              <template #default="{ row }">
                <ElTag :type="row.ready ? 'success' : 'danger'">
                  {{ row.ready ? '预检通过' : '预检未通过' }}
                </ElTag>
              </template>
            </ElTableColumn>
            <ElTableColumn label="状态说明" min-width="240" show-overflow-tooltip>
              <template #default="{ row }">{{ formatEmpty(row.statusMessage) }}</template>
            </ElTableColumn>
            <ElTableColumn label="下一步" min-width="280" show-overflow-tooltip>
              <template #default="{ row }">{{ formatEmpty(row.nextAction) }}</template>
            </ElTableColumn>
          </ElTable>
        </div>

        <div class="readiness-lists">
          <div v-if="readiness.blockingReasons.length > 0" class="readiness-list is-blocking">
            <h3>阻塞原因</h3>
            <ul>
              <li v-for="item in readiness.blockingReasons" :key="item">{{ item }}</li>
            </ul>
          </div>
          <div v-if="readiness.warnings.length > 0" class="readiness-list">
            <h3>警告</h3>
            <ul>
              <li v-for="item in readiness.warnings" :key="item">{{ item }}</li>
            </ul>
          </div>
          <div v-if="readiness.nextActions.length > 0" class="readiness-list">
            <h3>下一步</h3>
            <ul>
              <li v-for="item in readiness.nextActions" :key="item">{{ item }}</li>
            </ul>
          </div>
        </div>
      </div>
      <p v-else-if="readinessLoading" class="muted-text">正在读取后端采集配置。</p>
      <p v-else-if="!readinessError" class="muted-text">尚未获取采集就绪状态。</p>
    </section>

    <div class="filter-bar">
      <ElSelect
        v-model="query.status"
        clearable
        placeholder="状态"
        class="filter-item"
        @change="invalidateTaskListResults"
      >
        <ElOption
          v-for="item in taskStatusOptions"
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
        @change="invalidateTaskListResults"
      />
      <ElButton type="primary" :loading="loading" @click="search">查询</ElButton>
    </div>

    <ApiErrorAlert :error="error" />

    <ElTable :data="records" :loading="loading" empty-text="当前筛选条件下没有采集任务">
      <ElTableColumn label="ID" width="90">
        <template #default="{ row }">{{ formatEmpty(row.id) }}</template>
      </ElTableColumn>
      <ElTableColumn prop="taskNo" label="任务号" min-width="180" />
      <ElTableColumn label="触发方式" width="110">
        <template #default="{ row }">{{ getTriggerTypeLabel(row.triggerType) }}</template>
      </ElTableColumn>
      <ElTableColumn label="日期" width="120">
        <template #default="{ row }">{{ formatDate(row.taskDate) }}</template>
      </ElTableColumn>
      <ElTableColumn label="状态" width="140">
        <template #default="{ row }">
          <StatusTag :status="row.status" />
        </template>
      </ElTableColumn>
      <ElTableColumn label="抓取数" width="110">
        <template #default="{ row }">{{ formatCount(row.totalFetched) }}</template>
      </ElTableColumn>
      <ElTableColumn label="保存数" width="110">
        <template #default="{ row }">{{ formatCount(row.totalSaved) }}</template>
      </ElTableColumn>
      <ElTableColumn label="失败原因" min-width="220" show-overflow-tooltip>
        <template #default="{ row }">{{ formatEmpty(row.failureMessage) }}</template>
      </ElTableColumn>
      <ElTableColumn label="开始时间" width="180">
        <template #default="{ row }">{{ formatDateTime(row.startedAt) }}</template>
      </ElTableColumn>
      <ElTableColumn label="结束时间" width="180">
        <template #default="{ row }">{{ formatDateTime(row.finishedAt) }}</template>
      </ElTableColumn>
      <ElTableColumn label="操作" width="220" fixed="right">
        <template #default="{ row }">
          <div class="table-actions">
            <ElButton size="small" @click="openDetail(row.id)">详情</ElButton>
            <ElButton
              v-if="canResume(row.status)"
              size="small"
              type="primary"
              :loading="isResumeLoading(row.id)"
              :disabled="isCancelLoading(row.id)"
              @click="resumeTask(row.id)"
            >
              继续任务
            </ElButton>
            <ElButton
              v-if="canCancel(row.status)"
              size="small"
              type="danger"
              :loading="isCancelLoading(row.id)"
              :disabled="isResumeLoading(row.id)"
              @click="cancelTask(row.id)"
            >
              取消任务
            </ElButton>
          </div>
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

    <ElDrawer
      v-model="detailVisible"
      size="70%"
      title="采集任务详情"
      @close="invalidateDetailRequest"
      @closed="closeDetail"
    >
      <ElSkeleton v-if="detailLoading" :rows="8" animated />
      <div v-else-if="selectedTask" class="drawer-content">
        <dl class="description-list">
          <dt>任务ID</dt>
          <dd>{{ formatEmpty(selectedTask.id) }}</dd>
          <dt>任务号</dt>
          <dd>{{ selectedTask.taskNo }}</dd>
          <dt>触发方式</dt>
          <dd>{{ getTriggerTypeLabel(selectedTask.triggerType) }}</dd>
          <dt>任务日期</dt>
          <dd>{{ formatDate(selectedTask.taskDate) }}</dd>
          <dt>状态</dt>
          <dd><StatusTag :status="selectedTask.status" /></dd>
          <dt>开始时间</dt>
          <dd>{{ formatDateTime(selectedTask.startedAt) }}</dd>
          <dt>结束时间</dt>
          <dd>{{ formatDateTime(selectedTask.finishedAt) }}</dd>
          <dt>抓取数</dt>
          <dd>{{ formatCount(selectedTask.totalFetched) }}</dd>
          <dt>保存数</dt>
          <dd>{{ formatCount(selectedTask.totalSaved) }}</dd>
          <dt>失败原因</dt>
          <dd>{{ formatEmpty(selectedTask.failureMessage) }}</dd>
          <dt>创建时间</dt>
          <dd>{{ formatDateTime(selectedTask.createdAt) }}</dd>
          <dt>更新时间</dt>
          <dd>{{ formatDateTime(selectedTask.updatedAt) }}</dd>
        </dl>

        <div
          v-if="canResume(selectedTask.status) || canCancel(selectedTask.status)"
          class="drawer-actions"
        >
          <ElButton
            v-if="canResume(selectedTask.status)"
            type="primary"
            :loading="isResumeLoading(selectedTask.id)"
            :disabled="isCancelLoading(selectedTask.id)"
            @click="resumeTask(selectedTask.id)"
          >
            继续任务
          </ElButton>
          <ElButton
            v-if="canCancel(selectedTask.status)"
            type="danger"
            :loading="isCancelLoading(selectedTask.id)"
            :disabled="isResumeLoading(selectedTask.id)"
            @click="cancelTask(selectedTask.id)"
          >
            取消任务
          </ElButton>
        </div>

        <ElTable :data="selectedTask.runs" empty-text="暂无采集明细">
          <ElTableColumn label="运行ID" width="100">
            <template #default="{ row }">{{ formatEmpty(row.id) }}</template>
          </ElTableColumn>
          <ElTableColumn label="平台" width="120">
            <template #default="{ row }">{{ formatEmpty(row.platformName) }}</template>
          </ElTableColumn>
          <ElTableColumn label="平台ID" width="100">
            <template #default="{ row }">{{ formatEmpty(row.platformId) }}</template>
          </ElTableColumn>
          <ElTableColumn label="方向" width="140">
            <template #default="{ row }">{{ formatEmpty(row.directionName) }}</template>
          </ElTableColumn>
          <ElTableColumn label="方向ID" width="100">
            <template #default="{ row }">{{ formatEmpty(row.directionId) }}</template>
          </ElTableColumn>
          <ElTableColumn label="关键词" min-width="140" show-overflow-tooltip>
            <template #default="{ row }">{{ formatEmpty(row.keyword) }}</template>
          </ElTableColumn>
          <ElTableColumn label="搜索条件ID" width="120">
            <template #default="{ row }">{{ formatEmpty(row.searchConditionId) }}</template>
          </ElTableColumn>
          <ElTableColumn label="状态" width="140">
            <template #default="{ row }">
              <StatusTag :status="row.status" />
            </template>
          </ElTableColumn>
          <ElTableColumn label="页数" width="90">
            <template #default="{ row }">{{ formatCount(row.pageCount) }}</template>
          </ElTableColumn>
          <ElTableColumn label="抓取数" width="110">
            <template #default="{ row }">{{ formatCount(row.fetchedCount) }}</template>
          </ElTableColumn>
          <ElTableColumn label="保存数" width="110">
            <template #default="{ row }">{{ formatCount(row.savedCount) }}</template>
          </ElTableColumn>
          <ElTableColumn label="失败类型" width="160">
            <template #default="{ row }">{{ getFailureTypeLabel(row.failureType) }}</template>
          </ElTableColumn>
          <ElTableColumn label="失败原因" min-width="180" show-overflow-tooltip>
            <template #default="{ row }">{{ formatEmpty(row.failureMessage) }}</template>
          </ElTableColumn>
          <ElTableColumn label="人工处理提示" min-width="180" show-overflow-tooltip>
            <template #default="{ row }">{{ formatEmpty(row.manualActionHint) }}</template>
          </ElTableColumn>
          <ElTableColumn label="开始时间" width="180">
            <template #default="{ row }">{{ formatDateTime(row.startedAt) }}</template>
          </ElTableColumn>
          <ElTableColumn label="结束时间" width="180">
            <template #default="{ row }">{{ formatDateTime(row.finishedAt) }}</template>
          </ElTableColumn>
        </ElTable>
      </div>
    </ElDrawer>
  </PageContainer>
</template>

<style scoped>
.readiness-panel {
  padding-bottom: 18px;
  margin-bottom: 18px;
  border-bottom: 1px solid #e4e7ed;
}

.readiness-heading {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 14px;
}

.readiness-heading h2,
.readiness-detail-grid h3,
.readiness-list h3 {
  margin: 0;
  color: #303133;
}

.readiness-heading h2 {
  font-size: 18px;
  line-height: 1.4;
}

.readiness-heading p,
.muted-text {
  margin: 4px 0 0;
  color: #909399;
  font-size: 12px;
  line-height: 1.7;
}

.readiness-metrics {
  display: grid;
  grid-template-columns: repeat(5, minmax(120px, 1fr));
  gap: 12px;
  margin-bottom: 16px;
}

.readiness-metric {
  min-height: 72px;
  padding: 10px 12px;
  border: 1px solid #e4e7ed;
  background: #fafafa;
}

.readiness-metric span {
  display: block;
  color: #909399;
  font-size: 12px;
}

.readiness-metric strong {
  display: block;
  margin-top: 8px;
  color: #303133;
  font-size: 22px;
  line-height: 1.2;
}

.readiness-detail-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.2fr) minmax(0, 1fr);
  gap: 18px;
  margin-bottom: 14px;
}

.readiness-detail-grid h3,
.readiness-list h3 {
  margin-bottom: 8px;
  font-size: 14px;
}

.readiness-facts {
  display: grid;
  grid-template-columns: 96px minmax(0, 1fr);
  gap: 6px 10px;
  margin: 0;
  color: #606266;
  font-size: 13px;
  line-height: 1.6;
}

.readiness-facts dt {
  color: #909399;
}

.readiness-facts dd {
  min-width: 0;
  margin: 0;
  overflow-wrap: anywhere;
}

.readiness-lists {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
}

.platform-readiness {
  margin-bottom: 14px;
}

.platform-readiness h3 {
  margin: 0 0 8px;
  color: #303133;
  font-size: 14px;
}

.readiness-list {
  padding: 10px 12px;
  border-left: 4px solid #e6a23c;
  background: #fdf6ec;
}

.readiness-list.is-blocking {
  border-left-color: #f56c6c;
  background: #fef0f0;
}

.readiness-list ul {
  margin: 0;
  padding-left: 18px;
  color: #606266;
  font-size: 13px;
  line-height: 1.7;
}

.drawer-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
}

@media (max-width: 1100px) {
  .readiness-metrics {
    grid-template-columns: repeat(3, minmax(120px, 1fr));
  }
}

@media (max-width: 800px) {
  .readiness-heading {
    flex-direction: column;
  }

  .readiness-metrics,
  .readiness-detail-grid,
  .readiness-lists {
    grid-template-columns: 1fr;
  }
}
</style>
