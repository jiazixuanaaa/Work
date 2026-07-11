<script setup lang="ts">
import { ElMessage } from 'element-plus/es/components/message/index'
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'

import {
  SettingsService,
  type AppSettings,
  type BrowserProfileOption,
  type CollectionMode,
  type CollectionPlatformOption,
  type LlmProviderOption as ApiLlmProviderOption,
  type LlmProtocol,
  type LlmTest,
  type SettingsOptions,
  type UpdateAppSettingsRequest
} from '@/api/generated'
import { resolveApiError, unwrapData, type ApiFailure } from '@/api/client'
import ApiErrorAlert from '@/components/ApiErrorAlert.vue'
import PageContainer from '@/components/PageContainer.vue'
import { formatEmpty } from '@/utils/format'

type LlmProviderViewOption = {
  id: string
  label: string
  protocol: LlmProtocol
  baseUrl: string
  model: string
  apiKeyRequired: boolean
  description: string
  modelExamples: string[]
}

const router = useRouter()
const loading = ref(false)
const saving = ref(false)
const testingLlm = ref(false)
const error = ref<ApiFailure | null>(null)
const settings = ref<AppSettings | null>(null)
const providerOptions = ref<LlmProviderViewOption[]>([])
const browserProfiles = ref<BrowserProfileOption[]>([])
const browserProfileDiscoveryMessage = ref('')
const supportedPlatforms = ref<string[]>([])
const collectionPlatforms = ref<CollectionPlatformOption[]>([])
const bossExternalCollectorCommandExamples = ref<string[]>([])
const bossExternalCollectorOutputContract = ref('')
const llmTestResult = ref<LlmTest | null>(null)
const selectedProviderId = ref('')
const savedProviderId = ref('')
const llmAdvancedRef = ref<HTMLDetailsElement>()
const collectionAdvancedRef = ref<HTMLDetailsElement>()
const bossWorkerRef = ref<HTMLDetailsElement>()
let active = true
let loadSettingsRequestToken = 0
let saveSettingsRequestToken = 0
let llmTestRequestToken = 0

const form = reactive({
  collectorRealEnabled: false,
  collectorUserDataDir: '',
  collectorHeadless: false,
  collectorTargetLimit: 300,
  collectorPageTimeoutMs: 30000,
  bossExternalCollectorEnabled: false,
  bossExternalCollectorCommand: '',
  bossExternalCollectorTimeoutMs: 120000,
  llmProtocol: 'OPENAI_COMPATIBLE' as LlmProtocol,
  llmBaseUrl: '',
  llmModel: '',
  llmApiKey: '',
  clearLlmApiKey: false
})

const COLLECTOR_USER_DATA_DIR_MAX_LENGTH = 500
const BOSS_EXTERNAL_COLLECTOR_COMMAND_MAX_LENGTH = 1000
const LLM_BASE_URL_MAX_LENGTH = 255
const LLM_MODEL_MAX_LENGTH = 128
const LLM_API_KEY_MAX_LENGTH = 1000
const SUPPORTED_LLM_PROTOCOLS: LlmProtocol[] = [
  'OPENAI_COMPATIBLE',
  'OLLAMA',
  'ANTHROPIC',
  'GEMINI'
]

const selectedProvider = computed(() => {
  const matched = providerOptions.value.find((option) => option.id === selectedProviderId.value)
  if (matched) {
    return matched
  }

  return {
    id: selectedProviderId.value || 'current',
    label: form.llmProtocol === 'OLLAMA' ? '当前 Ollama 配置' : '当前 AI 配置',
    protocol: form.llmProtocol,
    baseUrl: form.llmBaseUrl,
    model: form.llmModel,
    apiKeyRequired: form.llmProtocol !== 'OLLAMA',
    description: providerOptions.value.length === 0
      ? '设置可选项加载后会显示后端支持的厂商配置。'
      : '当前配置不在后端预设列表中，可按厂商控制台手动填写。',
    modelExamples: [] as string[]
  }
})

const apiKeyRequired = computed(() => selectedProvider.value.apiKeyRequired)
const isCustomProvider = computed(() => selectedProviderId.value === 'custom-openai-compatible')
const providerChanged = computed(() => {
  return Boolean(savedProviderId.value) && selectedProviderId.value !== savedProviderId.value
})
const apiKeyNeedsReplacement = computed(() => apiKeyRequired.value && providerChanged.value)
const selectedBrowserProfile = computed(() => {
  const currentPath = normalizeBrowserUserDataDir(form.collectorUserDataDir)
  return browserProfiles.value.find((profile) => {
    return normalizeBrowserUserDataDir(profile.userDataDir) === currentPath
  })
})
const hasUndetectedBrowserPath = computed(() => {
  return Boolean(form.collectorUserDataDir.trim()) && !selectedBrowserProfile.value
})

const actionBusy = computed(() => loading.value || saving.value || testingLlm.value)

const modelExamplesText = computed(() => {
  return selectedProvider.value.modelExamples.length > 0
    ? selectedProvider.value.modelExamples.join('、')
    : '按厂商控制台模型 ID 填写'
})

const protocolText = computed(() => {
  if (form.llmProtocol === 'OLLAMA') {
    return 'Ollama 原生协议：POST {Base URL}/api/chat'
  }
  if (form.llmProtocol === 'ANTHROPIC') {
    return 'Anthropic Messages 协议：POST {Base URL}/v1/messages'
  }
  if (form.llmProtocol === 'GEMINI') {
    return 'Gemini 协议：POST {Base URL}/v1beta/models/{模型名称}:generateContent'
  }

  return 'OpenAI 兼容协议：POST {Base URL}/chat/completions'
})

const showBrowserWindow = computed({
  get: () => !form.collectorHeadless,
  set: (value: boolean) => {
    form.collectorHeadless = !value
  }
})

const collectorPageTimeoutSeconds = computed({
  get: () => Math.round(form.collectorPageTimeoutMs / 1000),
  set: (value: number) => {
    form.collectorPageTimeoutMs = Number.isFinite(value) ? Math.round(value) * 1000 : 0
  }
})

const bossExternalCollectorTimeoutSeconds = computed({
  get: () => Math.round(form.bossExternalCollectorTimeoutMs / 1000),
  set: (value: number) => {
    form.bossExternalCollectorTimeoutMs = Number.isFinite(value) ? Math.round(value) * 1000 : 0
  }
})

function toViewProvider(option: ApiLlmProviderOption): LlmProviderViewOption {
  return {
    id: option.code,
    label: option.name,
    protocol: option.protocol,
    baseUrl: option.defaultBaseUrl,
    model: option.defaultModel,
    apiKeyRequired: option.apiKeyRequired,
    description: option.description,
    modelExamples: option.modelExamples
  }
}

function applyOptions(data: SettingsOptions) {
  providerOptions.value = data.llmProviders.map(toViewProvider)
  browserProfiles.value = data.browserProfiles ?? []
  browserProfileDiscoveryMessage.value = data.browserProfileDiscoveryMessage || ''
  supportedPlatforms.value = data.collectionPlatformNames
  collectionPlatforms.value = data.collectionPlatforms
  bossExternalCollectorCommandExamples.value = data.bossExternalCollectorCommandExamples
  bossExternalCollectorOutputContract.value = data.bossExternalCollectorOutputContract
  if (!selectedProviderId.value && providerOptions.value.length > 0) {
    selectedProviderId.value = providerOptions.value[0].id
  }
}

function getCollectionModeLabel(mode: CollectionMode) {
  return mode === 'EXTERNAL_WORKER' ? '本地外部 worker' : '授权浏览器'
}

function getBrowserProfileLabel(profile: BrowserProfileOption) {
  return profile.recommended ? `${profile.browserName}（推荐）` : profile.browserName
}

function normalizeBrowserUserDataDir(value: string) {
  const trimmed = value.trim()
  const withoutTrailingSeparators = trimmed.replace(/[\\/]+$/, '')
  return (withoutTrailingSeparators || trimmed).toLowerCase()
}

function openManualBrowserPath() {
  openAdvanced(collectionAdvancedRef.value)
}

function applyToForm(data: AppSettings) {
  form.collectorRealEnabled = data.collectorRealEnabled
  form.collectorUserDataDir = data.collectorUserDataDir
  if (!form.collectorUserDataDir.trim()) {
    const defaultProfile = browserProfiles.value.find((profile) => profile.recommended)
      ?? browserProfiles.value[0]
    if (defaultProfile) {
      form.collectorUserDataDir = defaultProfile.userDataDir
    }
  }
  form.collectorHeadless = data.collectorHeadless
  form.collectorTargetLimit = data.collectorTargetLimit
  form.collectorPageTimeoutMs = data.collectorPageTimeoutMs
  form.bossExternalCollectorEnabled = data.bossExternalCollectorEnabled
  form.bossExternalCollectorCommand = data.bossExternalCollectorCommand
  form.bossExternalCollectorTimeoutMs = data.bossExternalCollectorTimeoutMs
  form.llmProtocol = data.llmProtocol
  form.llmBaseUrl = data.llmBaseUrl
  form.llmModel = data.llmModel
  form.llmApiKey = ''
  form.clearLlmApiKey = false
  const providerId = resolveProviderId(data)
  selectedProviderId.value = providerId
  savedProviderId.value = providerId
}

function resolveProviderId(data: AppSettings) {
  const matched = providerOptions.value.find((option) => {
    return option.protocol === data.llmProtocol && option.baseUrl === data.llmBaseUrl
  })
  if (matched) {
    return matched.id
  }

  const customOpenAi = providerOptions.value.find((option) => {
    return option.id === 'custom-openai-compatible' && data.llmProtocol === 'OPENAI_COMPATIBLE'
  })
  if (customOpenAi) {
    return customOpenAi.id
  }

  return providerOptions.value.find((option) => option.protocol === data.llmProtocol)?.id ?? ''
}

function handleProviderChange(providerId: string) {
  const option = providerOptions.value.find((item) => item.id === providerId)
  if (!option) {
    return
  }

  form.llmProtocol = option.protocol
  form.llmBaseUrl = option.baseUrl
  form.llmModel = option.model
  form.llmApiKey = ''
  form.clearLlmApiKey = false
}

function openAdvanced(element: HTMLDetailsElement | undefined) {
  if (element) {
    element.open = true
  }
}

async function loadSettings() {
  if (!active || loading.value || saving.value || testingLlm.value) {
    return
  }

  const requestToken = ++loadSettingsRequestToken
  loading.value = true
  error.value = null
  llmTestResult.value = null
  try {
    const [optionsResponse, settingsResponse] = await Promise.all([
      SettingsService.getSettingsOptions(),
      SettingsService.getSettings()
    ])
    if (!active || requestToken !== loadSettingsRequestToken) {
      return
    }
    applyOptions(unwrapData(optionsResponse))
    const data = unwrapData(settingsResponse)
    settings.value = data
    applyToForm(data)
  } catch (rawError) {
    if (!active || requestToken !== loadSettingsRequestToken) {
      return
    }
    error.value = resolveApiError(rawError)
  } finally {
    if (active && requestToken === loadSettingsRequestToken) {
      loading.value = false
    }
  }
}

function validate(): string | null {
  const trimmedBossExternalCollectorCommand = form.bossExternalCollectorCommand.trim()

  if (
    !Number.isSafeInteger(form.collectorTargetLimit) ||
    form.collectorTargetLimit < 1 ||
    form.collectorTargetLimit > 1000
  ) {
    openAdvanced(collectionAdvancedRef.value)
    return '单次采集目标岗位数需在 1 到 1000 之间'
  }
  if (
    !Number.isSafeInteger(form.collectorPageTimeoutMs) ||
    form.collectorPageTimeoutMs < 1000 ||
    form.collectorPageTimeoutMs > 120000
  ) {
    openAdvanced(collectionAdvancedRef.value)
    return '页面等待超时需在 1 到 120 秒之间'
  }
  if (
    !Number.isSafeInteger(form.bossExternalCollectorTimeoutMs) ||
    form.bossExternalCollectorTimeoutMs < 1000 ||
    form.bossExternalCollectorTimeoutMs > 600000
  ) {
    openAdvanced(bossWorkerRef.value)
    return 'BOSS 外部 worker 超时需在 1 到 600 秒之间'
  }
  if (form.collectorUserDataDir.trim().length > COLLECTOR_USER_DATA_DIR_MAX_LENGTH) {
    return `浏览器用户数据目录最多 ${COLLECTOR_USER_DATA_DIR_MAX_LENGTH} 个字符`
  }
  if (form.collectorRealEnabled && !form.collectorUserDataDir.trim()) {
    return '开启真实采集时必须填写浏览器用户数据目录'
  }
  if (form.bossExternalCollectorEnabled && !trimmedBossExternalCollectorCommand) {
    openAdvanced(bossWorkerRef.value)
    return '启用 BOSS 外部 worker 时必须填写本地 worker 命令'
  }
  if (trimmedBossExternalCollectorCommand.length > BOSS_EXTERNAL_COLLECTOR_COMMAND_MAX_LENGTH) {
    openAdvanced(bossWorkerRef.value)
    return `BOSS 外部 worker 命令最多 ${BOSS_EXTERNAL_COLLECTOR_COMMAND_MAX_LENGTH} 个字符`
  }
  if (!SUPPORTED_LLM_PROTOCOLS.includes(form.llmProtocol)) {
    return '请选择有效的 AI 服务协议'
  }
  if (!form.llmBaseUrl.trim()) {
    openAdvanced(llmAdvancedRef.value)
    return '请选择 AI 服务并填写 Base URL'
  }
  if (!form.llmModel.trim()) {
    return '请填写 AI 模型名称'
  }
  if (form.llmBaseUrl.trim().length > LLM_BASE_URL_MAX_LENGTH) {
    openAdvanced(llmAdvancedRef.value)
    return `AI 服务 Base URL 最多 ${LLM_BASE_URL_MAX_LENGTH} 个字符`
  }
  if (form.llmModel.trim().length > LLM_MODEL_MAX_LENGTH) {
    return `AI 模型名称最多 ${LLM_MODEL_MAX_LENGTH} 个字符`
  }
  if (form.llmApiKey.trim().length > LLM_API_KEY_MAX_LENGTH) {
    return `AI 服务 API Key 最多 ${LLM_API_KEY_MAX_LENGTH} 个字符`
  }
  if (apiKeyRequired.value && form.clearLlmApiKey && !form.llmApiKey.trim()) {
    openAdvanced(llmAdvancedRef.value)
    return '当前 AI 服务需要 API Key；清空前请先切换到本地 Ollama 或输入新 Key'
  }
  if (
    apiKeyRequired.value &&
    (apiKeyNeedsReplacement.value || !settings.value?.llmApiKeyConfigured) &&
    !form.llmApiKey.trim()
  ) {
    return apiKeyNeedsReplacement.value
      ? '切换云端 AI 厂商后需要重新填写该厂商的 API Key'
      : '当前 AI 服务需要填写 API Key'
  }

  return null
}

async function testLlmSettings() {
  if (!active || testingLlm.value || loading.value || saving.value) {
    return
  }

  const requestToken = ++llmTestRequestToken
  testingLlm.value = true
  error.value = null
  llmTestResult.value = null
  try {
    const data = unwrapData(await SettingsService.testLlmSettings())
    if (!active || requestToken !== llmTestRequestToken) {
      return
    }
    llmTestResult.value = data
    if (data.success) {
      ElMessage.success('AI 服务测试通过')
    } else {
      ElMessage.warning(data.message || 'AI 服务测试未通过')
    }
  } catch (rawError) {
    if (!active || requestToken !== llmTestRequestToken) {
      return
    }
    error.value = resolveApiError(rawError)
  } finally {
    if (active && requestToken === llmTestRequestToken) {
      testingLlm.value = false
    }
  }
}

async function persistSettings(showSuccess: boolean) {
  if (!active || saving.value || loading.value || testingLlm.value) {
    return false
  }

  const validationMessage = validate()
  if (validationMessage) {
    ElMessage.warning(validationMessage)
    return false
  }

  const requestToken = ++saveSettingsRequestToken
  loadSettingsRequestToken += 1
  llmTestRequestToken += 1
  saving.value = true
  error.value = null
  llmTestResult.value = null
  const payload: UpdateAppSettingsRequest = {
    collectorRealEnabled: form.collectorRealEnabled,
    collectorUserDataDir: form.collectorUserDataDir.trim(),
    collectorHeadless: form.collectorHeadless,
    collectorTargetLimit: form.collectorTargetLimit,
    collectorPageTimeoutMs: form.collectorPageTimeoutMs,
    bossExternalCollectorEnabled: form.bossExternalCollectorEnabled,
    bossExternalCollectorCommand: form.bossExternalCollectorCommand.trim(),
    bossExternalCollectorTimeoutMs: form.bossExternalCollectorTimeoutMs,
    llmProtocol: form.llmProtocol,
    llmBaseUrl: form.llmBaseUrl.trim(),
    llmModel: form.llmModel.trim(),
    clearLlmApiKey: form.clearLlmApiKey
  }
  if (form.llmApiKey.trim()) {
    payload.llmApiKey = form.llmApiKey.trim()
  }

  try {
    const data = unwrapData(await SettingsService.updateSettings({ requestBody: payload }))
    if (!active || requestToken !== saveSettingsRequestToken) {
      return
    }
    settings.value = data
    applyToForm(data)
    if (showSuccess) {
      ElMessage.success('配置已保存并立即生效')
    }
    return true
  } catch (rawError) {
    if (!active || requestToken !== saveSettingsRequestToken) {
      return
    }
    error.value = resolveApiError(rawError)
    if (/浏览器|目录|路径/.test(error.value.message)) {
      openAdvanced(collectionAdvancedRef.value)
    }
    return false
  } finally {
    if (active && requestToken === saveSettingsRequestToken) {
      saving.value = false
    }
  }
}

async function saveSettings() {
  await persistSettings(true)
}

async function saveAndTestLlm() {
  const saved = await persistSettings(false)
  if (!saved || !active) {
    return
  }

  ElMessage.success('配置已保存，正在测试 AI 服务')
  await testLlmSettings()
}

function resetForm() {
  if (actionBusy.value) {
    return
  }

  if (settings.value) {
    applyToForm(settings.value)
  }
}

function openCollectionTasks() {
  if (actionBusy.value) {
    return
  }

  void router.push('/collection/tasks')
}

onMounted(loadSettings)
onBeforeUnmount(() => {
  active = false
  loadSettingsRequestToken += 1
  saveSettingsRequestToken += 1
  llmTestRequestToken += 1
})
</script>

<template>
  <PageContainer title="系统设置">
    <template #actions>
      <ElButton :loading="loading" :disabled="saving || testingLlm" @click="loadSettings">
        刷新
      </ElButton>
      <ElButton :disabled="actionBusy" @click="resetForm">重置</ElButton>
      <ElButton :disabled="actionBusy" @click="openCollectionTasks">
        查看采集就绪状态
      </ElButton>
      <ElButton
        :loading="saving || testingLlm"
        :disabled="loading"
        @click="saveAndTestLlm"
      >
        保存并测试 AI
      </ElButton>
      <ElButton type="primary" :loading="saving" :disabled="loading || testingLlm" @click="saveSettings">
        保存并生效
      </ElButton>
    </template>

    <ApiErrorAlert :error="error" />

    <ElAlert
      class="settings-hint"
      type="info"
      show-icon
      :closable="false"
      title="本页配置真实采集和 AI 技能提取。系统不会保存招聘平台账号密码，也不会绕过登录、验证码或平台风控。"
    />

    <div v-loading="loading" class="settings-body">
      <section class="settings-section">
        <div class="section-heading">
          <h2>1. AI 技能提取服务</h2>
          <p>采集到岗位后，后端会调用这里配置的模型，把岗位描述提取成技能标签。</p>
        </div>

        <ElForm label-width="180px" label-position="right" :disabled="actionBusy">
          <ElFormItem label="AI 服务厂商">
            <ElSelect
              v-model="selectedProviderId"
              class="wide-control"
              :loading="loading"
              :disabled="providerOptions.length === 0"
              @change="handleProviderChange"
            >
              <ElOption
                v-for="option in providerOptions"
                :key="option.id"
                :label="option.label"
                :value="option.id"
              />
            </ElSelect>
          </ElFormItem>

          <div class="info-block">
            <div class="info-title">{{ selectedProvider.label }}</div>
            <div class="info-row">
              <span>{{ selectedProvider.description }}</span>
              <ElTag :type="selectedProvider.apiKeyRequired ? 'warning' : 'success'">
                {{ selectedProvider.apiKeyRequired ? '需要 API Key' : '无需 API Key' }}
              </ElTag>
            </div>
          </div>

          <ElAlert
            v-if="llmTestResult"
            class="llm-test-result"
            :type="llmTestResult.success ? 'success' : 'error'"
            show-icon
            :closable="false"
            :title="llmTestResult.message"
          >
            <div class="llm-test-meta">
              <span>Provider：{{ formatEmpty(llmTestResult.provider) }}</span>
              <span>模型：{{ formatEmpty(llmTestResult.model) }}</span>
              <span>技能数：{{ formatEmpty(llmTestResult.extractedSkillCount) }}</span>
            </div>
          </ElAlert>

          <ElFormItem v-if="isCustomProvider" label="Base URL">
            <ElInput
              v-model="form.llmBaseUrl"
              class="wide-control"
              placeholder="填写 OpenAI 兼容服务的 API 地址"
              :maxlength="LLM_BASE_URL_MAX_LENGTH"
              show-word-limit
            />
          </ElFormItem>

          <ElFormItem label="模型名称">
            <ElInput
              v-model="form.llmModel"
              class="wide-control"
              placeholder="例如 deepseek-chat、qwen-plus、qwen2.5:7b"
              :maxlength="LLM_MODEL_MAX_LENGTH"
            />
          </ElFormItem>

          <ElFormItem label="API Key 状态">
            <ElTag v-if="apiKeyNeedsReplacement" type="warning">切换厂商后需重新填写</ElTag>
            <ElTag v-else-if="settings?.llmApiKeyConfigured" type="success">已配置</ElTag>
            <ElTag v-else-if="apiKeyRequired" type="danger">未配置</ElTag>
            <ElTag v-else type="info">当前协议不需要</ElTag>
            <span class="field-hint">密钥不会从查询接口回显，保存后页面会清空输入框。</span>
          </ElFormItem>

          <ElFormItem v-if="apiKeyRequired" label="API Key">
            <ElInput
              v-model="form.llmApiKey"
              class="wide-control"
              type="password"
              placeholder="输入新的 API Key；已有 Key 时留空表示不修改"
              :maxlength="LLM_API_KEY_MAX_LENGTH"
              show-password
              show-word-limit
              @input="form.clearLlmApiKey = false"
            />
          </ElFormItem>

          <details ref="llmAdvancedRef" class="advanced-settings">
            <summary>高级连接设置</summary>
            <div class="advanced-content">
              <ElFormItem v-if="!isCustomProvider" label="Base URL">
                <ElInput
                  v-model="form.llmBaseUrl"
                  class="wide-control"
                  placeholder="选择厂商后自动填入，也可以按厂商控制台修改"
                  :maxlength="LLM_BASE_URL_MAX_LENGTH"
                  show-word-limit
                />
              </ElFormItem>

              <div class="advanced-meta">
                <div>{{ protocolText }}</div>
                <div>模型示例：{{ modelExamplesText }}</div>
              </div>

              <ElFormItem label="清空已保存 Key">
                <ElSwitch v-model="form.clearLlmApiKey" @change="form.llmApiKey = ''" />
                <span class="field-hint">
                  仅切换到本地 Ollama 或替换密钥时使用。
                </span>
              </ElFormItem>
            </div>
          </details>
        </ElForm>
      </section>

      <section class="settings-section">
        <div class="section-heading">
          <h2>2. 招聘平台采集</h2>
          <p>采集器复用本机浏览器登录态访问招聘平台，平台账号仍在浏览器里登录，不在系统里填写。</p>
        </div>

        <ElForm label-width="180px" label-position="right" :disabled="actionBusy">
          <ElFormItem label="开启真实采集">
            <ElSwitch v-model="form.collectorRealEnabled" />
            <span class="field-hint">
              关闭时不会抓取真实岗位，任务会停在需要人工配置的状态。
            </span>
          </ElFormItem>

          <ElFormItem label="采集浏览器">
            <div class="browser-profile-field">
              <ElSelect
                v-if="browserProfiles.length > 0"
                v-model="form.collectorUserDataDir"
                class="wide-control"
                placeholder="选择已登录招聘平台的浏览器"
              >
                <ElOption
                  v-if="hasUndetectedBrowserPath"
                  label="已保存路径（未自动检测）"
                  :value="form.collectorUserDataDir"
                />
                <ElOption
                  v-for="profile in browserProfiles"
                  :key="`${profile.browserCode}:${profile.userDataDir}`"
                  :label="getBrowserProfileLabel(profile)"
                  :value="profile.userDataDir"
                />
              </ElSelect>

              <ElAlert
                class="browser-discovery-result"
                :type="browserProfiles.length > 0 ? 'info' : 'warning'"
                show-icon
                :closable="false"
                :title="browserProfileDiscoveryMessage || (browserProfiles.length > 0
                  ? '已自动检测本机浏览器。'
                  : '未自动检测到可用浏览器目录。')"
              />

              <div v-if="selectedBrowserProfile" class="browser-profile-detail">
                <div class="browser-profile-path">{{ selectedBrowserProfile.userDataDir }}</div>
                <div>{{ selectedBrowserProfile.setupHint }}</div>
              </div>

              <div v-else-if="hasUndetectedBrowserPath" class="browser-profile-detail">
                当前使用已保存的手动目录：
                <span class="browser-profile-path">{{ form.collectorUserDataDir }}</span>
              </div>

              <ElButton
                v-if="browserProfiles.length === 0"
                class="manual-path-button"
                @click="openManualBrowserPath"
              >
                手动填写目录
              </ElButton>
            </div>
          </ElFormItem>

          <details ref="collectionAdvancedRef" class="advanced-settings">
            <summary>采集参数与平台能力</summary>
            <div class="advanced-content">
              <ElFormItem label="手动浏览器目录">
                <ElInput
                  v-model="form.collectorUserDataDir"
                  class="wide-control"
                  placeholder="例如 C:\Users\你的用户名\AppData\Local\Google\Chrome\User Data"
                  :maxlength="COLLECTOR_USER_DATA_DIR_MAX_LENGTH"
                  show-word-limit
                />
              </ElFormItem>

              <div class="path-examples">
                <div>Chrome：<code>C:\Users\你的用户名\AppData\Local\Google\Chrome\User Data</code></div>
                <div>Edge：<code>C:\Users\你的用户名\AppData\Local\Microsoft\Edge\User Data</code></div>
              </div>

              <ElFormItem label="显示浏览器窗口运行">
                <ElSwitch v-model="showBrowserWindow" />
              </ElFormItem>

              <ElFormItem label="单次最多采集岗位数">
                <ElInputNumber v-model="form.collectorTargetLimit" :min="1" :max="1000" :step="10" />
              </ElFormItem>

              <ElFormItem label="页面等待超时（秒）">
                <ElInputNumber v-model="collectorPageTimeoutSeconds" :min="1" :max="120" :step="5" />
              </ElFormItem>

              <ElTable
                v-if="collectionPlatforms.length > 0"
                class="platform-capability-table"
                :data="collectionPlatforms"
                size="small"
              >
                <ElTableColumn label="平台" min-width="150">
                  <template #default="{ row }">
                    <div>{{ formatEmpty(row.name) }}</div>
                    <div class="table-subtext">{{ formatEmpty(row.code) }}</div>
                  </template>
                </ElTableColumn>
                <ElTableColumn label="推荐方式" min-width="170">
                  <template #default="{ row }">
                    <ElTag :type="row.recommendedMode === 'EXTERNAL_WORKER' ? 'warning' : 'info'">
                      {{ getCollectionModeLabel(row.recommendedMode) }}
                    </ElTag>
                  </template>
                </ElTableColumn>
                <ElTableColumn label="支持方式" min-width="230">
                  <template #default="{ row }">
                    <div class="mode-tags">
                      <ElTag
                        v-for="mode in row.supportedModes"
                        :key="mode"
                        effect="plain"
                        :type="mode === 'EXTERNAL_WORKER' ? 'warning' : 'info'"
                      >
                        {{ getCollectionModeLabel(mode) }}
                      </ElTag>
                    </div>
                  </template>
                </ElTableColumn>
                <ElTableColumn label="配置说明" prop="setupSummary" min-width="320" show-overflow-tooltip />
              </ElTable>

              <div v-else class="platform-list">
                <ElTag v-for="platform in supportedPlatforms" :key="platform" effect="plain">
                  {{ platform }}
                </ElTag>
                <ElTag v-if="supportedPlatforms.length === 0" type="info" effect="plain">
                  暂无后端平台选项
                </ElTag>
              </div>
            </div>
          </details>

          <details
            ref="bossWorkerRef"
            class="advanced-settings"
            :open="form.bossExternalCollectorEnabled"
          >
            <summary>
              <span>BOSS 外部 worker（可选）</span>
              <ElTag :type="form.bossExternalCollectorEnabled ? 'warning' : 'info'">
                {{ form.bossExternalCollectorEnabled ? '已启用' : '未启用' }}
              </ElTag>
            </summary>
            <div class="advanced-content">
              <ElFormItem label="启用 BOSS worker">
                <ElSwitch v-model="form.bossExternalCollectorEnabled" />
              </ElFormItem>

              <template v-if="form.bossExternalCollectorEnabled">
                <ElFormItem label="worker 命令">
                  <ElInput
                    v-model="form.bossExternalCollectorCommand"
                    class="wide-control"
                    type="textarea"
                    :rows="3"
                    placeholder="例如 python G:\tools\boss-worker\boss_worker.py"
                    :maxlength="BOSS_EXTERNAL_COLLECTOR_COMMAND_MAX_LENGTH"
                    show-word-limit
                  />
                </ElFormItem>

                <ElFormItem label="worker 超时（秒）">
                  <ElInputNumber
                    v-model="bossExternalCollectorTimeoutSeconds"
                    :min="1"
                    :max="600"
                    :step="10"
                  />
                </ElFormItem>

                <div class="worker-hint">
                  <div v-if="bossExternalCollectorCommandExamples.length > 0" class="command-examples">
                    <div class="muted-text">命令示例：</div>
                    <code
                      v-for="example in bossExternalCollectorCommandExamples"
                      :key="example"
                    >
                      {{ example }}
                    </code>
                  </div>
                  <div v-if="bossExternalCollectorOutputContract" class="muted-text">
                    输出契约：{{ bossExternalCollectorOutputContract }}
                  </div>
                </div>
              </template>
            </div>
          </details>
        </ElForm>
      </section>

      <section class="settings-section">
        <div class="section-heading">
          <h2>3. 保存后如何开始</h2>
          <p>配置页只负责让采集器和 AI 服务可用，实际采集范围由搜索条件和采集任务决定。</p>
        </div>

        <ol class="next-steps">
          <li>到“搜索条件”配置岗位关键词、城市、经验和薪资范围。</li>
          <li>到“市场总览”或“采集任务”创建一键全范围采集任务。</li>
          <li>如果任务进入等待人工处理，按任务详情提示完成平台登录、验证码或访问确认后继续任务。</li>
        </ol>

        <ElDivider content-position="left">只读运行信息</ElDivider>
        <ElForm label-width="180px" label-position="right">
          <ElFormItem label="每日采集调度 cron">
            <span class="readonly-value">{{ settings?.dailyCron || '-' }}</span>
            <span class="field-hint">定时任务启动时装载，修改需改环境变量并重启后端。</span>
          </ElFormItem>
        </ElForm>
      </section>
    </div>
  </PageContainer>
</template>

<style scoped>
.settings-hint {
  margin-bottom: 16px;
}

.settings-body {
  max-width: 1040px;
}

.settings-section {
  padding: 18px 0 24px;
  border-bottom: 1px solid #e4e7ed;
}

.settings-section:first-child {
  padding-top: 0;
}

.settings-section:last-child {
  border-bottom: 0;
}

.section-heading {
  margin-bottom: 16px;
}

.section-heading h2 {
  margin: 0 0 6px;
  color: #303133;
  font-size: 18px;
  font-weight: 700;
  line-height: 1.4;
}

.section-heading p {
  margin: 0;
  color: #606266;
  font-size: 13px;
  line-height: 1.7;
}

.wide-control {
  width: min(100%, 620px);
}

.browser-profile-field {
  display: grid;
  gap: 10px;
  width: min(100%, 620px);
}

.browser-discovery-result {
  width: 100%;
}

.browser-profile-detail {
  color: #606266;
  font-size: 12px;
  line-height: 1.7;
}

.browser-profile-path {
  overflow-wrap: anywhere;
  color: #303133;
  font-family: Consolas, Monaco, 'Courier New', monospace;
}

.manual-path-button {
  justify-self: start;
}

.advanced-settings {
  margin: 12px 0;
  border-top: 1px solid #e4e7ed;
  border-bottom: 1px solid #e4e7ed;
}

.advanced-settings + .advanced-settings {
  margin-top: 16px;
}

.advanced-settings summary {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  min-height: 44px;
  color: #606266;
  cursor: pointer;
  font-size: 14px;
  font-weight: 600;
  line-height: 1.5;
}

.advanced-settings[open] summary {
  color: #303133;
}

.advanced-content {
  padding: 14px 0 4px;
}

.advanced-meta {
  margin: 0 0 16px 180px;
  color: #909399;
  font-size: 12px;
  line-height: 1.8;
}

.info-block {
  margin: 0 0 18px 180px;
  padding: 12px 14px;
  border-left: 4px solid #409eff;
  background: #f5f7fa;
}

.worker-hint {
  margin: 0 0 18px 180px;
  padding: 12px 14px;
  border-left: 4px solid #909399;
  background: #fafafa;
}

.command-examples {
  display: grid;
  gap: 6px;
  margin: 8px 0;
}

.command-examples code {
  display: block;
  overflow-wrap: anywhere;
  color: #303133;
  font-family: Consolas, Monaco, 'Courier New', monospace;
}

.llm-test-result {
  margin: 0 0 18px 180px;
  max-width: 620px;
}

.llm-test-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  font-size: 12px;
}

.info-title {
  margin-bottom: 8px;
  color: #303133;
  font-weight: 700;
}

.info-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 6px;
  color: #606266;
  font-size: 13px;
  line-height: 1.7;
}

.muted-text {
  color: #909399;
  font-size: 12px;
  line-height: 1.7;
}

.field-hint {
  margin-left: 12px;
  color: #909399;
  font-size: 12px;
}

.platform-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 18px;
}

.platform-capability-table {
  margin-bottom: 18px;
}

.mode-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.path-examples {
  margin: -4px 0 18px 180px;
  color: #606266;
  font-size: 12px;
  line-height: 1.8;
}

.path-examples code {
  color: #303133;
  font-family: Consolas, Monaco, 'Courier New', monospace;
}

.next-steps {
  margin: 0 0 20px 20px;
  padding: 0;
  color: #606266;
  font-size: 13px;
  line-height: 1.9;
}

.readonly-value {
  color: #303133;
  font-weight: 600;
}

@media (max-width: 900px) {
  .settings-section :deep(.el-form-item) {
    display: block;
  }

  .settings-section :deep(.el-form-item__label) {
    display: flex;
    justify-content: flex-start;
    width: auto !important;
    height: auto;
    margin-bottom: 6px;
    line-height: 1.5;
  }

  .settings-section :deep(.el-form-item__content) {
    min-width: 0;
    margin-left: 0 !important;
  }

  .wide-control,
  .browser-profile-field {
    width: 100%;
  }

  .info-block,
  .worker-hint,
  .llm-test-result,
  .path-examples,
  .advanced-meta {
    margin-left: 0;
  }

  .info-row {
    align-items: flex-start;
    flex-direction: column;
  }

  .field-hint {
    display: block;
    margin-left: 0;
    margin-top: 4px;
  }
}
</style>
