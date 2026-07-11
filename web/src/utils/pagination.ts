export function getLastPageNo(total: number, pageSize: number) {
  if (!Number.isFinite(total) || total <= 0 || !Number.isFinite(pageSize) || pageSize <= 0) {
    return 1
  }

  return Math.max(1, Math.ceil(total / pageSize))
}
