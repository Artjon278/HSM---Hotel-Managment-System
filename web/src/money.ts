import type { Currency } from './api'

/** Amounts are whole numbers everywhere: cents for EUR, lek for ALL. */
export function formatMoney(amount: number, currency: Currency): string {
  return currency === 'EUR' ? `${plain(amount, currency)} €` : `${plain(amount, currency)} L`
}

/** The amount as typed in a field, without the currency sign. */
export function plain(amount: number, currency: Currency): string {
  const whole = currency === 'EUR' ? Math.floor(amount / 100) : amount
  const grouped = String(whole).replace(/\B(?=(\d{3})+$)/g, '.')
  return currency === 'EUR' ? `${grouped},${String(amount % 100).padStart(2, '0')}` : grouped
}

/** Reads "12,50", "12.5" or "1.250". Returns null when it is not an amount in this currency. */
export function parseMoney(text: string, currency: Currency): number | null {
  const value = text.replace(/\s/g, '')
  const match = /^(\d{1,3}(?:\.\d{3})+|\d+)(?:[.,](\d{1,2}))?$/.exec(value)
  if (!match) return null
  const whole = Number(match[1].replaceAll('.', ''))
  if (currency === 'ALL') return match[2] === undefined ? whole : null
  return whole * 100 + Number((match[2] ?? '').padEnd(2, '0'))
}
