<script setup lang="ts">
import type { FormInstance, FormRules } from 'element-plus'
import { ElMessage } from 'element-plus/es/components/message/index'
import { ElMessageBox } from 'element-plus/es/components/message-box/index'
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'

import {
  PersonalSkillService,
  type PersonalSkill,
  type PersonalSkillRequest,
  type SkillCategory
} from '@/api/generated'
import { resolveApiError, unwrapData, type ApiFailure } from '@/api/client'
import ApiErrorAlert from '@/components/ApiErrorAlert.vue'
import PageContainer from '@/components/PageContainer.vue'
import {
  getSkillCategoryLabel,
  getSkillLevelLabel,
  skillCategoryOptions,
  skillLevelOptions
} from '@/utils/constants'
import {
  formatDateTime,
  formatEmpty,
  formatNormalizedName,
  toOptionalText
} from '@/utils/format'
import {
  createIntegerRangeValidator,
  createOptionalTrimmedTextValidator,
  createRequiredTrimmedTextValidator
} from '@/utils/validation'

const loading = ref(false)
const saving = ref(false)
const deleteConfirmingId = ref<number | null>(null)
const deletingId = ref<number | null>(null)
const dialogVisible = ref(false)
const editingId = ref<number | null>(null)
const error = ref<ApiFailure | null>(null)
const records = ref<PersonalSkill[]>([])
const formRef = ref<FormInstance>()
const filter = reactive({
  category: undefined as SkillCategory | undefined,
  keyword: ''
})
const form = reactive<PersonalSkillRequest>({
  skillName: '',
  category: 'backend',
  currentLevel: 0,
  targetLevel: 3,
  priorityEnabled: true,
  note: ''
})
let skillListRequestToken = 0
let saveSkillRequestToken = 0
let deleteSkillRequestToken = 0
let componentActive = true

type PersonalSkillListScope = {
  category: SkillCategory | undefined
  keyword: string | undefined
}

const SKILL_NAME_MAX_LENGTH = 100
const NOTE_MAX_LENGTH = 1000
const SKILL_LEVEL_MIN = 0
const SKILL_LEVEL_MAX = 5
const dialogTitle = computed(() => (editingId.value ? '编辑个人技能' : '新建个人技能'))

function isDeleteLoading(id: number) {
  return deleteConfirmingId.value === id || deletingId.value === id
}

function isDeleteActionLocked(id: number) {
  return (
    isDeleteLoading(id) ||
    (deleteConfirmingId.value !== null && deleteConfirmingId.value !== id) ||
    (deletingId.value !== null && deletingId.value !== id)
  )
}

const rules: FormRules<PersonalSkillRequest> = {
  skillName: [
    {
      validator: createRequiredTrimmedTextValidator(
        '请输入技能名称',
        SKILL_NAME_MAX_LENGTH,
        `技能名称最多 ${SKILL_NAME_MAX_LENGTH} 字`
      ),
      trigger: 'blur'
    }
  ],
  category: [{ required: true, message: '请选择分类', trigger: 'change' }],
  currentLevel: [
    {
      validator: createIntegerRangeValidator(
        '请选择当前等级',
        SKILL_LEVEL_MIN,
        SKILL_LEVEL_MAX,
        `当前等级必须是 ${SKILL_LEVEL_MIN}-${SKILL_LEVEL_MAX} 之间的整数`
      ),
      trigger: 'change'
    }
  ],
  targetLevel: [
    {
      validator: createIntegerRangeValidator(
        '请选择目标等级',
        SKILL_LEVEL_MIN,
        SKILL_LEVEL_MAX,
        `目标等级必须是 ${SKILL_LEVEL_MIN}-${SKILL_LEVEL_MAX} 之间的整数`
      ),
      trigger: 'change'
    }
  ],
  note: [
    {
      validator: createOptionalTrimmedTextValidator(
        NOTE_MAX_LENGTH,
        `备注最多 ${NOTE_MAX_LENGTH} 字`
      ),
      trigger: 'blur'
    }
  ]
}

function resetForm() {
  editingId.value = null
  form.skillName = ''
  form.category = 'backend'
  form.currentLevel = 0
  form.targetLevel = 3
  form.priorityEnabled = true
  form.note = ''
}

function clearFormValidation() {
  void nextTick(() => {
    if (!componentActive) {
      return
    }

    formRef.value?.clearValidate()
  })
}

function isCurrentSkillListScope(scope: PersonalSkillListScope) {
  return filter.category === scope.category && toOptionalText(filter.keyword) === scope.keyword
}

function invalidateSkillResults() {
  if (!componentActive) {
    return
  }

  skillListRequestToken += 1
  records.value = []
  error.value = null
  loading.value = false
}

async function loadSkills() {
  if (!componentActive) {
    return
  }

  const requestToken = ++skillListRequestToken
  const scope = {
    category: filter.category,
    keyword: toOptionalText(filter.keyword)
  }
  const params = {
    category: scope.category,
    keyword: scope.keyword
  }
  loading.value = true
  error.value = null

  try {
    const response = await PersonalSkillService.listPersonalSkills(params)

    if (
      !componentActive ||
      requestToken !== skillListRequestToken ||
      !isCurrentSkillListScope(scope)
    ) {
      return
    }

    records.value = unwrapData(response)
  } catch (currentError) {
    if (
      !componentActive ||
      requestToken !== skillListRequestToken ||
      !isCurrentSkillListScope(scope)
    ) {
      return
    }

    error.value = resolveApiError(currentError)
  } finally {
    if (componentActive && requestToken === skillListRequestToken) {
      loading.value = false
    }
  }
}

function openCreateDialog() {
  if (!componentActive) {
    return
  }

  resetForm()
  dialogVisible.value = true
  clearFormValidation()
}

function openEditDialog(row: PersonalSkill) {
  if (!componentActive) {
    return
  }

  editingId.value = row.id
  form.skillName = row.skillName
  form.category = row.category
  form.currentLevel = row.currentLevel
  form.targetLevel = row.targetLevel
  form.priorityEnabled = row.priorityEnabled
  form.note = row.note
  dialogVisible.value = true
  clearFormValidation()
}

async function saveSkill() {
  if (!componentActive || !formRef.value || saving.value) {
    return
  }

  const requestToken = ++saveSkillRequestToken
  error.value = null
  saving.value = true

  try {
    const valid = await formRef.value.validate().catch(() => false)
    if (!componentActive || requestToken !== saveSkillRequestToken) {
      return
    }

    if (!valid) {
      return
    }

    const requestBody: PersonalSkillRequest = {
      skillName: form.skillName.trim(),
      category: form.category,
      currentLevel: form.currentLevel,
      targetLevel: form.targetLevel,
      priorityEnabled: form.priorityEnabled,
      note: form.note?.trim() || ''
    }

    if (editingId.value) {
      await PersonalSkillService.updatePersonalSkill({
        id: editingId.value,
        requestBody
      })
    } else {
      await PersonalSkillService.createPersonalSkill({
        requestBody
      })
    }

    if (!componentActive || requestToken !== saveSkillRequestToken) {
      return
    }

    ElMessage.success('个人技能已保存')
    dialogVisible.value = false
    await loadSkills()
  } catch (currentError) {
    if (!componentActive || requestToken !== saveSkillRequestToken) {
      return
    }

    error.value = resolveApiError(currentError)
  } finally {
    if (componentActive && requestToken === saveSkillRequestToken) {
      saving.value = false
    }
  }
}

async function deleteSkill(row: PersonalSkill) {
  if (!componentActive || deleteConfirmingId.value !== null || deletingId.value !== null) {
    return
  }

  deleteConfirmingId.value = row.id
  try {
    const confirmed = await ElMessageBox.confirm(`确认删除 ${row.skillName}？`, '删除个人技能', {
      type: 'warning',
      confirmButtonText: '确认',
      cancelButtonText: '返回'
    })
      .then(() => true)
      .catch(() => false)

    if (!componentActive) {
      return
    }

    if (!confirmed) {
      return
    }
  } finally {
    if (componentActive && deleteConfirmingId.value === row.id) {
      deleteConfirmingId.value = null
    }
  }

  if (!componentActive || deletingId.value !== null) {
    return
  }

  const requestToken = ++deleteSkillRequestToken
  deletingId.value = row.id
  error.value = null

  try {
    await PersonalSkillService.deletePersonalSkill({ id: row.id })
    if (!componentActive || requestToken !== deleteSkillRequestToken) {
      return
    }

    ElMessage.success('个人技能已删除')
    await loadSkills()
  } catch (currentError) {
    if (!componentActive || requestToken !== deleteSkillRequestToken) {
      return
    }

    error.value = resolveApiError(currentError)
  } finally {
    if (
      componentActive &&
      deletingId.value === row.id &&
      requestToken === deleteSkillRequestToken
    ) {
      deletingId.value = null
    }
  }
}

onBeforeUnmount(() => {
  componentActive = false
  skillListRequestToken += 1
  saveSkillRequestToken += 1
  deleteSkillRequestToken += 1
})

onMounted(loadSkills)
</script>

<template>
  <PageContainer title="个人技能画像">
    <template #actions>
      <ElButton type="primary" @click="openCreateDialog">添加技能</ElButton>
    </template>

    <div class="filter-bar">
      <ElSelect
        v-model="filter.category"
        clearable
        placeholder="分类"
        class="filter-item"
        @change="invalidateSkillResults"
      >
        <ElOption
          v-for="item in skillCategoryOptions"
          :key="item.value"
          :label="item.label"
          :value="item.value"
        />
      </ElSelect>
      <ElInput
        v-model="filter.keyword"
        clearable
        placeholder="技能关键词"
        class="filter-item"
        @input="invalidateSkillResults"
        @clear="invalidateSkillResults"
      />
      <ElButton type="primary" :loading="loading" @click="loadSkills">查询</ElButton>
    </div>

    <ApiErrorAlert :error="error" />

    <ElTable :data="records" :loading="loading" empty-text="暂无个人技能，请先添加技能">
      <ElTableColumn label="ID" width="90">
        <template #default="{ row }">{{ formatEmpty(row.id) }}</template>
      </ElTableColumn>
      <ElTableColumn label="标准技能ID" width="120">
        <template #default="{ row }">{{ formatEmpty(row.skillId) }}</template>
      </ElTableColumn>
      <ElTableColumn label="技能" min-width="160">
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
      <ElTableColumn label="当前等级" width="180">
        <template #default="{ row }">{{ getSkillLevelLabel(row.currentLevel) }}</template>
      </ElTableColumn>
      <ElTableColumn label="目标等级" width="180">
        <template #default="{ row }">{{ getSkillLevelLabel(row.targetLevel) }}</template>
      </ElTableColumn>
      <ElTableColumn label="是否参与推荐" width="130">
        <template #default="{ row }">
          <ElSwitch v-model="row.priorityEnabled" disabled />
        </template>
      </ElTableColumn>
      <ElTableColumn label="备注" min-width="200" show-overflow-tooltip>
        <template #default="{ row }">{{ formatEmpty(row.note) }}</template>
      </ElTableColumn>
      <ElTableColumn label="更新时间" width="180">
        <template #default="{ row }">{{ formatDateTime(row.updatedAt) }}</template>
      </ElTableColumn>
      <ElTableColumn label="操作" width="150" fixed="right">
        <template #default="{ row }">
          <div class="table-actions">
            <ElButton size="small" :disabled="isDeleteLoading(row.id)" @click="openEditDialog(row)">
              编辑
            </ElButton>
            <ElButton
              size="small"
              type="danger"
              :loading="isDeleteLoading(row.id)"
              :disabled="isDeleteActionLocked(row.id)"
              @click="deleteSkill(row)"
            >
              删除
            </ElButton>
          </div>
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
      <ElForm ref="formRef" :model="form" :rules="rules" label-width="108px">
        <ElFormItem label="技能名称" prop="skillName">
          <ElInput v-model="form.skillName" :maxlength="SKILL_NAME_MAX_LENGTH" show-word-limit />
        </ElFormItem>
        <ElFormItem label="分类" prop="category">
          <ElSelect v-model="form.category" style="width: 100%">
            <ElOption
              v-for="item in skillCategoryOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </ElSelect>
        </ElFormItem>
        <ElFormItem label="当前等级" prop="currentLevel">
          <ElSelect v-model="form.currentLevel" style="width: 100%">
            <ElOption
              v-for="item in skillLevelOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </ElSelect>
        </ElFormItem>
        <ElFormItem label="目标等级" prop="targetLevel">
          <ElSelect v-model="form.targetLevel" style="width: 100%">
            <ElOption
              v-for="item in skillLevelOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </ElSelect>
        </ElFormItem>
        <ElFormItem label="参与推荐" prop="priorityEnabled">
          <ElSwitch v-model="form.priorityEnabled" />
        </ElFormItem>
        <ElFormItem label="备注" prop="note">
          <ElInput
            v-model="form.note"
            type="textarea"
            :rows="4"
            :maxlength="NOTE_MAX_LENGTH"
            show-word-limit
          />
        </ElFormItem>
      </ElForm>
      <template #footer>
        <ElButton :disabled="saving" @click="dialogVisible = false">取消</ElButton>
        <ElButton type="primary" :loading="saving" @click="saveSkill">保存</ElButton>
      </template>
    </ElDialog>
  </PageContainer>
</template>
