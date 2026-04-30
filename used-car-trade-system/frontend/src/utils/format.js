const backendBase = (import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080').replace(/\/$/, '')

export function formatPrice(value) {
  if (value === null || value === undefined || value === '') return '--'
  return `￥${Number(value).toLocaleString('zh-CN')}`
}

export function formatMileage(value) {
  if (value === null || value === undefined || value === '') return '--'
  return `${Number(value).toLocaleString('zh-CN')} km`
}

export function formatDateTime(value) {
  if (!value) return '--'
  return new Date(value).toLocaleString('zh-CN', { hour12: false })
}

export function resolveAssetUrl(path) {
  if (!path) return ''
  if (/^https?:\/\//.test(path)) return path
  return `${backendBase}${path}`
}

export function statusLabel(status) {
  const map = {
    DRAFT: '草稿',
    PENDING: '待审核',
    ON_SALE: '在售',
    OFF_SHELF: '已下架',
    REJECTED: '已驳回',
    SOLD: '已成交',
    INIT: '待联系',
    CONTACTED: '已联系',
    CLOSED: '已关闭',
    SUCCESS: '交易成功',
  }
  return map[status] || status
}
