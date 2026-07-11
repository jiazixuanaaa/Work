import type {
  CityScope,
  FailureType,
  LearningItemStatus,
  SkillCategory,
  TaskStatus,
  TriggerType
} from '@/api/generated'

export const taskStatusMeta: Record<TaskStatus, { label: string; type: string }> = {
  PENDING: { label: '待执行', type: 'info' },
  RUNNING: { label: '执行中', type: 'primary' },
  WAITING_MANUAL: { label: '等待人工处理', type: 'warning' },
  SUCCESS: { label: '成功', type: 'success' },
  PARTIAL_SUCCESS: { label: '部分成功', type: 'warning' },
  FAILED: { label: '失败', type: 'danger' },
  CANCELED: { label: '已取消', type: 'info' }
}

export const taskStatusOptions = Object.entries(taskStatusMeta).map(([value, meta]) => ({
  value: value as TaskStatus,
  label: meta.label
}))

export const triggerTypeMeta: Record<TriggerType, string> = {
  SCHEDULED: '定时',
  MANUAL: '手动'
}

export function getTriggerTypeLabel(value: TriggerType | string) {
  return triggerTypeMeta[value as TriggerType] || value
}

export const failureTypeMeta: Record<FailureType, string> = {
  LOGIN_REQUIRED: '需要登录',
  CAPTCHA_REQUIRED: '需要验证码',
  ACCESS_LIMITED: '访问受限',
  PAGE_STRUCTURE_CHANGED: '页面结构变化',
  NETWORK_ERROR: '网络错误',
  UNKNOWN: '未知错误'
}

export function getFailureTypeLabel(value: string | null | undefined) {
  if (!value) {
    return '-'
  }

  return failureTypeMeta[value as FailureType] || value
}

export const cityScopeMeta: Record<CityScope, string> = {
  NATIONAL: '全国',
  CITY: '城市'
}

export function getCityScopeLabel(value: CityScope | string) {
  return cityScopeMeta[value as CityScope] || value
}

export const cityScopeOptions = Object.entries(cityScopeMeta).map(([value, label]) => ({
  value: value as CityScope,
  label
}))

export const skillCategoryMeta: Record<SkillCategory, string> = {
  backend: '后端开发',
  database: '数据库',
  middleware: '中间件',
  cloud_native: '云原生',
  ai: 'AI/大模型',
  data: '数据开发',
  frontend: '前端',
  architecture: '架构能力',
  foundation: '基础能力',
  soft_skill: '软技能'
}

export function getSkillCategoryLabel(value: SkillCategory | string) {
  return skillCategoryMeta[value as SkillCategory] || value
}

export const skillCategoryOptions = Object.entries(skillCategoryMeta).map(([value, label]) => ({
  value: value as SkillCategory,
  label
}))

export const skillLevelMeta: Record<number, string> = {
  0: '不会',
  1: '了解概念',
  2: '能按教程使用',
  3: '能在项目中熟练使用',
  4: '有完整项目经验',
  5: '能独立设计、排障和优化'
}

export function getSkillLevelLabel(value: number | null | undefined) {
  if (value === null || value === undefined) {
    return '-'
  }

  const label = skillLevelMeta[value]
  return label ? `${value} ${label}` : String(value)
}

export const skillLevelOptions = Object.entries(skillLevelMeta).map(([value, label]) => ({
  value: Number(value),
  label: `${value} ${label}`
}))

export const learningItemStatusMeta: Record<LearningItemStatus, { label: string; type: string }> = {
  NOT_STARTED: { label: '未开始', type: 'info' },
  IN_PROGRESS: { label: '进行中', type: 'primary' },
  DONE: { label: '已完成', type: 'success' },
  SKIPPED: { label: '已跳过', type: 'warning' }
}
