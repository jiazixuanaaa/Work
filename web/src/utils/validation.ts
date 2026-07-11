import type { FormItemRule } from 'element-plus'

function toTrimmedText(value: unknown) {
  return String(value ?? '').trim()
}

export function createRequiredTrimmedTextValidator(
  requiredMessage: string,
  maxLength?: number,
  maxLengthMessage = `最多 ${maxLength} 字`
): FormItemRule['validator'] {
  return (_rule, value, callback) => {
    const text = toTrimmedText(value)

    if (!text) {
      callback(new Error(requiredMessage))
      return
    }

    if (maxLength !== undefined && text.length > maxLength) {
      callback(new Error(maxLengthMessage))
      return
    }

    callback()
  }
}

export function createOptionalTrimmedTextValidator(
  maxLength: number,
  maxLengthMessage = `最多 ${maxLength} 字`
): FormItemRule['validator'] {
  return (_rule, value, callback) => {
    const text = toTrimmedText(value)

    if (text.length > maxLength) {
      callback(new Error(maxLengthMessage))
      return
    }

    callback()
  }
}

export function createIntegerRangeValidator(
  requiredMessage: string,
  min: number,
  max: number,
  rangeMessage = `请输入 ${min}-${max} 之间的整数`
): FormItemRule['validator'] {
  return (_rule, value, callback) => {
    if (!Number.isSafeInteger(value)) {
      callback(new Error(requiredMessage))
      return
    }

    if (value < min || value > max) {
      callback(new Error(rangeMessage))
      return
    }

    callback()
  }
}
