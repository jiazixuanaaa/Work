const currencyFormatter = new Intl.NumberFormat('zh-CN', {
  style: 'currency',
  currency: 'CNY',
  maximumFractionDigits: 0
})

const integerFormatter = new Intl.NumberFormat('zh-CN', {
  maximumFractionDigits: 0
})

const dateOnlyPattern = /^\d{4}-\d{2}-\d{2}$/
type DateRangeValue = [string, string] | string[] | null | undefined

export function formatEmpty(value: string | number | null | undefined) {
  if (value === null || value === undefined) {
    return '-'
  }

  if (typeof value === 'string' && value.trim() === '') {
    return '-'
  }

  return String(value)
}

export function formatTextList(values: string[] | null | undefined) {
  const normalizedValues = Array.from(
    new Set((values || []).map((value) => value.trim()).filter((value) => value.length > 0))
  )

  return normalizedValues.length > 0 ? normalizedValues.join('、') : '-'
}

export function formatDate(value: string | Date | null | undefined) {
  if (!value) {
    return '-'
  }

  if (typeof value === 'string') {
    const trimmedValue = value.trim()

    if (!trimmedValue) {
      return '-'
    }

    if (dateOnlyPattern.test(trimmedValue)) {
      return trimmedValue
    }

    value = trimmedValue
  }

  const date = value instanceof Date ? value : new Date(value)

  if (Number.isNaN(date.getTime())) {
    return '-'
  }

  return [
    date.getFullYear(),
    String(date.getMonth() + 1).padStart(2, '0'),
    String(date.getDate()).padStart(2, '0')
  ].join('-')
}

export function formatDateTime(value: string | null | undefined) {
  if (!value) {
    return '-'
  }

  const date = new Date(value)

  if (Number.isNaN(date.getTime())) {
    return '-'
  }

  return [
    formatDate(date),
    [
      String(date.getHours()).padStart(2, '0'),
      String(date.getMinutes()).padStart(2, '0'),
      String(date.getSeconds()).padStart(2, '0')
    ].join(':')
  ].join(' ')
}

export function formatMoney(value: number | null | undefined) {
  if (value === null || value === undefined || !Number.isFinite(value)) {
    return '-'
  }

  return currencyFormatter.format(value)
}

export function formatCount(value: number | null | undefined) {
  if (value === null || value === undefined || !Number.isFinite(value)) {
    return '-'
  }

  return integerFormatter.format(value)
}

export function formatSalaryRange(min: number | null | undefined, max: number | null | undefined) {
  const hasMin = min !== null && min !== undefined && Number.isFinite(min)
  const hasMax = max !== null && max !== undefined && Number.isFinite(max)

  if (!hasMin && !hasMax) {
    return '-'
  }

  if (hasMin && hasMax) {
    if (min > max) {
      return '-'
    }

    if (min === max) {
      return formatMoney(min)
    }

    return `${formatMoney(min)} - ${formatMoney(max)}`
  }

  if (hasMin) {
    return `${formatMoney(min)} 起`
  }

  return `最高 ${formatMoney(max)}`
}

export function formatJobSalary(
  salaryText: string | null | undefined,
  salaryMin: number | null | undefined,
  salaryMax: number | null | undefined
) {
  const rawSalary = salaryText?.trim() || ''
  const parsedSalary = formatSalaryRange(salaryMin, salaryMax)

  if (!rawSalary) {
    return parsedSalary === '-' ? '-' : `${parsedSalary}/月`
  }

  if (parsedSalary === '-') {
    return rawSalary
  }

  return `${rawSalary}（${parsedSalary}/月）`
}

export function formatPercent(value: number | null | undefined) {
  if (value === null || value === undefined || !Number.isFinite(value)) {
    return '-'
  }

  return `${(value * 100).toFixed(2)}%`
}

export function formatScore(value: number | null | undefined) {
  if (value === null || value === undefined || !Number.isFinite(value)) {
    return '-'
  }

  return value.toFixed(2)
}

export function toOptionalText(value: string | null | undefined) {
  const trimmed = value?.trim() || ''

  return trimmed || undefined
}

export function formatNormalizedName(
  skillName: string | null | undefined,
  normalizedName: string | null | undefined
) {
  const normalized = toOptionalText(normalizedName)
  const original = toOptionalText(skillName)

  return normalized && normalized !== original ? normalized : ''
}

export function recentDateRange(days = 30): [string, string] {
  const end = new Date()
  const start = new Date()
  start.setDate(end.getDate() - days + 1)

  return [formatDate(start), formatDate(end)]
}

export function isCompleteDateRange(value: DateRangeValue): value is [string, string] {
  if (!Array.isArray(value) || value.length !== 2) {
    return false
  }

  const [startDate, endDate] = value.map((date) => date.trim())

  return dateOnlyPattern.test(startDate) && dateOnlyPattern.test(endDate)
}

export function normalizeDateRange(value: DateRangeValue, days = 30): [string, string] {
  if (!isCompleteDateRange(value)) {
    return recentDateRange(days)
  }

  const [startDate, endDate] = value

  return [startDate.trim(), endDate.trim()]
}
