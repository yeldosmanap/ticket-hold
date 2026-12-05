const dateFmt = new Intl.DateTimeFormat('ru-RU', { dateStyle: 'medium', timeStyle: 'short' })
const moneyFmt = new Intl.NumberFormat('ru-RU', { maximumFractionDigits: 2 })

export function formatDate(value) {
  if (!value) return '—'
  const d = new Date(value)
  return Number.isNaN(d.getTime()) ? String(value) : dateFmt.format(d)
}

export function formatMoney(value) {
  if (value === undefined || value === null || value === '') return '—'
  const n = Number(value)
  return Number.isNaN(n) ? String(value) : moneyFmt.format(n)
}

export function newIdempotencyKey() {
  return crypto.randomUUID()
}
