export const asArray = (value) => {
  if (Array.isArray(value)) return value
  if (Array.isArray(value?.data)) return value.data
  if (Array.isArray(value?.content)) return value.content
  return []
}
export const getId = (item) => item?.id ?? item?.slotId ?? item?.bookingId ?? item?.paymentId
export const fmtDate = (value) => value ? new Date(value).toLocaleString([], {dateStyle:'medium', timeStyle:'short'}) : '—'
export const fmtMoney = (value) => value == null ? '—' : new Intl.NumberFormat('en-US', {style:'currency', currency:'USD'}).format(value)
export const isAvailable = (slot) => slot?.available ?? slot?.isAvailable ?? slot?.availability === 'AVAILABLE'
