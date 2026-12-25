export function toNumber(value: any): number {
  if (value === null || value === undefined || value === '') return 0
  if (typeof value === 'number') return value
  if (typeof value === 'string') {
    const n = Number(value)
    return isNaN(n) ? 0 : n
  }
  return Number(value) || 0
}

export function formatMoney(value: any, decimals = 2): string {
  return toNumber(value).toFixed(decimals)
}

export function formatMoneyWithSymbol(value: any, decimals = 2, symbol = '¥'): string {
  return symbol + toNumber(value).toFixed(decimals)
}

export function formatPercent(value: any, decimals = 1): string {
  return toNumber(value).toFixed(decimals) + '%'
}

export function formatThousands(value: any, decimals = 2): string {
  const n = toNumber(value)
  return n.toLocaleString('zh-CN', {
    minimumFractionDigits: decimals,
    maximumFractionDigits: decimals
  })
}

export function formatThousandsWithSymbol(value: any, decimals = 2, symbol = '¥'): string {
  return symbol + formatThousands(value, decimals)
}