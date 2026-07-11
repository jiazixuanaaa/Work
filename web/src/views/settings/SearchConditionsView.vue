<script setup lang="ts">
import type { FormInstance, FormRules } from 'element-plus'
import { ElMessage } from 'element-plus/es/components/message/index'
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'

import {
  SearchConditionService,
  type SearchCondition,
  type SearchConditionRequest
} from '@/api/generated'
import { resolveApiError, unwrapData, type ApiFailure } from '@/api/client'
import ApiErrorAlert from '@/components/ApiErrorAlert.vue'
import PageContainer from '@/components/PageContainer.vue'
import { useDictionaryStore } from '@/stores/dictionaries'
import { cityScopeOptions, getCityScopeLabel } from '@/utils/constants'
import { formatDateTime, formatEmpty } from '@/utils/format'
import {
  createOptionalTrimmedTextValidator,
  createRequiredTrimmedTextValidator
} from '@/utils/validation'

const dictionaries = useDictionaryStore()
const loading = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)
const editingId = ref<number | null>(null)
const unavailableEditingDirection = ref<{ id: number; name: string } | null>(null)
const error = ref<ApiFailure | null>(null)
const records = ref<SearchCondition[]>([])
const formRef = ref<FormInstance>()
const filter = reactive({
  directionId: undefined as number | undefined,
  enabled: undefined as boolean | undefined
})
const form = reactive<SearchConditionRequest>({
  directionId: 0,
  keyword: '',
  cityScope: 'NATIONAL',
  cityName: '',
  experience: '',
  salaryRange: '',
  enabled: true
})
let conditionListRequestToken = 0
let saveConditionRequestToken = 0
let createDialogRequestToken = 0
let componentActive = true

type SearchConditionListScope = {
  directionId: number | undefined
  enabled: boolean | undefined
}

const KEYWORD_MAX_LENGTH = 100
const SEARCH_TEXT_MAX_LENGTH = 64
const dialogTitle = computed(() => (editingId.value ? '编辑搜索条件' : '新建搜索条件'))

function isEnabledDirectionId(value: unknown) {
  return (
    Number.isSafeInteger(value) &&
    dictionaries.directions.some((direction) => direction.id === value)
  )
}

const rules: FormRules<SearchConditionRequest> = {
  directionId: [
    {
      validator: (_rule, value, callback) => {
        if (!Number.isSafeInteger(value) || value <= 0) {
          callback(new Error('请选择方向'))
          return
        }

        if (!isEnabledDirectionId(value)) {
          callback(new Error('请选择启用方向'))
          return
        }

        callback()
      },
      trigger: 'change'
    }
  ],
  keyword: [
    {
      validator: createRequiredTrimmedTextValidator(
        '请输入关键词',
        KEYWORD_MAX_LENGTH,
        `关键词最多 ${KEYWORD_MAX_LENGTH} 字`
      ),
      trigger: 'blur'
    }
  ],
  cityScope: [{ required: true, message: '请选择城市范围', trigger: 'change' }],
  cityName: [
    {
      validator: (_rule, value, callback) => {
        const cityName = String(value ?? '').trim()

        if (form.cityScope === 'CITY' && !cityName) {
          callback(new Error('请输入城市'))
          return
        }

        if (cityName.length > SEARCH_TEXT_MAX_LENGTH) {
          callback(new Error(`城市最多 ${SEARCH_TEXT_MAX_LENGTH} 字`))
          return
        }

        callback()
      },
      trigger: 'blur'
    }
  ],
  experience: [
    {
      validator: createOptionalTrimmedTextValidator(
        SEARCH_TEXT_MAX_LENGTH,
        `经验最多 ${SEARCH_TEXT_MAX_LENGTH} 字`
      ),
      trigger: 'blur'
    }
  ],
  salaryRange: [
    {
      validator: createOptionalTrimmedTextValidator(
        SEARCH_TEXT_MAX_LENGTH,
        `薪资最多 ${SEARCH_TEXT_MAX_LENGTH} 字`
      ),
      trigger: 'blur'
    }
  ]
}

function resetForm() {
  editingId.value = null
  unavailableEditingDirection.value = null
  form.directionId = 0
  form.keyword = ''
  form.cityScope = 'NATIONAL'
  form.cityName = ''
  form.experience = ''
  form.salaryRange = ''
  form.enabled = true
}

function clearFormValidation() {
  void nextTick(() => {
    if (!componentActive) {
      return
    }

    formRef.value?.clearValidate()
  })
}

function isCurrentConditionListScope(scope: SearchConditionListScope) {
  return filter.directionId === scope.directionId && filter.enabled === scope.enabled
}

function invalidateConditionResults() {
  if (!componentActive) {
    return
  }

  conditionListRequestToken += 1
  records.value = []
  error.value = null
  loading.value = false
}

async function loadConditions() {
  if (!componentActive || dictionaries.loading) {
    return
  }

  const requestToken = ++conditionListRequestToken
  error.value = null
  const dictionariesReady = await dictionaries.ensureDictionariesLoaded()

  if (!componentActive || requestToken !== conditionListRequestToken || !dictionariesReady) {
    return
  }

  const scope = {
    directionId: filter.directionId,
    enabled: filter.enabled
  }
  const params = {
    directionId: scope.directionId,
    enabled: scope.enabled
  }
  loading.value = true
  error.value = null

  try {
    const response = await SearchConditionService.listSearchConditions(params)

    if (
      !componentActive ||
      requestToken !== conditionListRequestToken ||
      !isCurrentConditionListScope(scope)
    ) {
      return
    }

    records.value = unwrapData(response)
  } catch (currentError) {
    if (
      !componentActive ||
      requestToken !== conditionListRequestToken ||
      !isCurrentConditionListScope(scope)
    ) {
      return
    }

    error.value = resolveApiError(currentError)
  } finally {
    if (componentActive && requestToken === conditionListRequestToken) {
      loading.value = false
    }
  }
}

async function openCreateDialog() {
  if (!componentActive || dictionaries.loading) {
    return
  }

  const requestToken = ++createDialogRequestToken
  error.value = null
  const dictionariesReady = await dictionaries.ensureDictionariesLoaded()

  if (!componentActive || requestToken !== createDialogRequestToken || !dictionariesReady) {
    return
  }

  if (dictionaries.directions.length === 0) {
    ElMessage.warning('暂无可用方向，无法新建搜索条件')
    return
  }

  resetForm()
  dialogVisible.value = true
  clearFormValidation()
}

async function openEditDialog(row: SearchCondition) {
  if (!componentActive || dictionaries.loading) {
    return
  }

  const requestToken = ++createDialogRequestToken
  error.value = null
  const dictionariesReady = await dictionaries.ensureDictionariesLoaded()

  if (!componentActive || requestToken !== createDialogRequestToken || !dictionariesReady) {
    return
  }

  editingId.value = row.id
  if (isEnabledDirectionId(row.directionId)) {
    unavailableEditingDirection.value = null
    form.directionId = row.directionId
  } else {
    unavailableEditingDirection.value = {
      id: row.directionId,
      name: row.directionName
    }
    form.directionId = 0
    ElMessage.warning('当前方向已停用或不可用，请重新选择启用方向')
  }
  form.keyword = row.keyword
  form.cityScope = row.cityScope
  form.cityName = row.cityScope === 'CITY' ? row.cityName : ''
  form.experience = row.experience
  form.salaryRange = row.salaryRange
  form.enabled = row.enabled
  dialogVisible.value = true
  clearFormValidation()
}

function handleCityScopeChange() {
  if (form.cityScope === 'NATIONAL') {
    form.cityName = ''
  }

  formRef.value?.clearValidate('cityName')
}

async function saveCondition() {
  if (!componentActive || !formRef.value || saving.value || dictionaries.loading) {
    return
  }

  const requestToken = ++saveConditionRequestToken
  error.value = null
  saving.value = true

  try {
    error.value = null
    const dictionariesReady = await dictionaries.ensureDictionariesLoaded()

    if (!componentActive || requestToken !== saveConditionRequestToken || !dictionariesReady) {
      return
    }

    const valid = await formRef.value.validate().catch(() => false)
    if (!componentActive || requestToken !== saveConditionRequestToken) {
      return
    }

    if (!valid) {
      return
    }

    const requestBody: SearchConditionRequest = {
      directionId: form.directionId,
      keyword: form.keyword.trim(),
      cityScope: form.cityScope,
      cityName: form.cityScope === 'CITY' ? form.cityName?.trim() || '' : '',
      experience: form.experience?.trim() || '',
      salaryRange: form.salaryRange?.trim() || '',
      enabled: form.enabled
    }

    if (editingId.value) {
      await SearchConditionService.updateSearchCondition({
        id: editingId.value,
        requestBody
      })
    } else {
      await SearchConditionService.createSearchCondition({
        requestBody
      })
    }

    if (!componentActive || requestToken !== saveConditionRequestToken) {
      return
    }

    ElMessage.success('搜索条件已保存')
    dialogVisible.value = false
    await loadConditions()
  } catch (currentError) {
    if (!componentActive || requestToken !== saveConditionRequestToken) {
      return
    }

    error.value = resolveApiError(currentError)
  } finally {
    if (componentActive && requestToken === saveConditionRequestToken) {
      saving.value = false
    }
  }
}

onBeforeUnmount(() => {
  componentActive = false
  conditionListRequestToken += 1
  saveConditionRequestToken += 1
  createDialogRequestToken += 1
})

onMounted(async () => {
  await dictionaries.loadDictionaries()
  if (!componentActive || !dictionaries.loaded) {
    return
  }

  await loadConditions()
})
</script>

<template>
  <PageContainer title="搜索条件">
    <template #actions>
      <ElButton
        type="primary"
        :loading="dictionaries.loading"
        :disabled="dictionaries.loading"
        @click="openCreateDialog"
      >
        新建搜索条件
      </ElButton>
    </template>

    <div class="filter-bar">
      <ElSelect
        v-model="filter.directionId"
        clearable
        placeholder="方向"
        class="filter-item"
        :loading="dictionaries.loading"
        :disabled="dictionaries.loading"
        @change="invalidateConditionResults"
      >
        <ElOption
          v-for="direction in dictionaries.directions"
          :key="direction.id"
          :label="direction.name"
          :value="direction.id"
        />
      </ElSelect>
      <ElSelect
        v-model="filter.enabled"
        clearable
        placeholder="启用状态"
        class="filter-item"
        @change="invalidateConditionResults"
      >
        <ElOption label="启用" :value="true" />
        <ElOption label="停用" :value="false" />
      </ElSelect>
      <ElButton
        type="primary"
        :loading="loading || dictionaries.loading"
        :disabled="dictionaries.loading"
        @click="loadConditions"
      >
        查询
      </ElButton>
    </div>

    <ApiErrorAlert :error="error || dictionaries.error" />

    <ElTable :data="records" :loading="loading" empty-text="暂无搜索条件，请先新建搜索条件">
      <ElTableColumn prop="id" label="ID" width="90" />
      <ElTableColumn label="方向ID" width="100">
        <template #default="{ row }">{{ formatEmpty(row.directionId) }}</template>
      </ElTableColumn>
      <ElTableColumn label="方向" width="150">
        <template #default="{ row }">{{ formatEmpty(row.directionName) }}</template>
      </ElTableColumn>
      <ElTableColumn label="关键词" min-width="160" show-overflow-tooltip>
        <template #default="{ row }">{{ formatEmpty(row.keyword) }}</template>
      </ElTableColumn>
      <ElTableColumn label="城市范围" width="120">
        <template #default="{ row }">{{ getCityScopeLabel(row.cityScope) }}</template>
      </ElTableColumn>
      <ElTableColumn label="城市" width="120" show-overflow-tooltip>
        <template #default="{ row }">{{ formatEmpty(row.cityName) }}</template>
      </ElTableColumn>
      <ElTableColumn label="经验" width="140" show-overflow-tooltip>
        <template #default="{ row }">{{ formatEmpty(row.experience) }}</template>
      </ElTableColumn>
      <ElTableColumn label="薪资" width="140" show-overflow-tooltip>
        <template #default="{ row }">{{ formatEmpty(row.salaryRange) }}</template>
      </ElTableColumn>
      <ElTableColumn label="启用" width="100">
        <template #default="{ row }">
          <ElSwitch v-model="row.enabled" disabled />
        </template>
      </ElTableColumn>
      <ElTableColumn label="更新时间" width="180">
        <template #default="{ row }">{{ formatDateTime(row.updatedAt) }}</template>
      </ElTableColumn>
      <ElTableColumn label="操作" width="100" fixed="right">
        <template #default="{ row }">
          <ElButton size="small" :disabled="dictionaries.loading" @click="openEditDialog(row)">编辑</ElButton>
        </template>
      </ElTableColumn>
    </ElTable>

    <ElDialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="min(560px, calc(100vw - 32px))"
      :close-on-click-modal="!saving"
      :close-on-press-escape="!saving"
      :show-close="!saving"
    >
      <ElAlert
        v-if="unavailableEditingDirection"
        type="warning"
        :closable="false"
        show-icon
        class="dialog-alert"
        :title="`当前记录原方向 ${formatEmpty(unavailableEditingDirection.name)}（ID：${formatEmpty(unavailableEditingDirection.id)}）已停用或不可用，请重新选择启用方向`"
      />
      <ElForm ref="formRef" :model="form" :rules="rules" label-width="96px">
        <ElFormItem label="方向" prop="directionId">
          <ElSelect
            v-model="form.directionId"
            placeholder="方向"
            style="width: 100%"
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
        </ElFormItem>
        <ElFormItem label="关键词" prop="keyword">
          <ElInput v-model="form.keyword" :maxlength="KEYWORD_MAX_LENGTH" show-word-limit />
        </ElFormItem>
        <ElFormItem label="城市范围" prop="cityScope">
          <ElSelect v-model="form.cityScope" style="width: 100%" @change="handleCityScopeChange">
            <ElOption
              v-for="item in cityScopeOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </ElSelect>
        </ElFormItem>
        <ElFormItem label="城市" prop="cityName">
          <ElInput
            v-model="form.cityName"
            :disabled="form.cityScope !== 'CITY'"
            :maxlength="SEARCH_TEXT_MAX_LENGTH"
            show-word-limit
          />
        </ElFormItem>
        <ElFormItem label="经验" prop="experience">
          <ElInput v-model="form.experience" :maxlength="SEARCH_TEXT_MAX_LENGTH" show-word-limit />
        </ElFormItem>
        <ElFormItem label="薪资" prop="salaryRange">
          <ElInput
            v-model="form.salaryRange"
            :maxlength="SEARCH_TEXT_MAX_LENGTH"
            show-word-limit
          />
        </ElFormItem>
        <ElFormItem label="启用" prop="enabled">
          <ElSwitch v-model="form.enabled" />
        </ElFormItem>
      </ElForm>
      <template #footer>
        <ElButton :disabled="saving" @click="dialogVisible = false">取消</ElButton>
        <ElButton
          type="primary"
          :loading="saving || dictionaries.loading"
          :disabled="dictionaries.loading"
          @click="saveCondition"
        >
          保存
        </ElButton>
      </template>
    </ElDialog>
  </PageContainer>
</template>

<style scoped>
.dialog-alert {
  margin-bottom: 16px;
}
</style>
