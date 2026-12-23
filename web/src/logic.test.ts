import { expect, test } from 'vitest'
import type { Permission } from './api'
import { menuFor } from './menu'
import { formatMoney, parseMoney } from './money'

const owner: Permission[] = ['SELL', 'BOOK', 'CLIENTS', 'CATALOG', 'REFUND', 'REPORTS', 'EXPENSES', 'PEOPLE', 'SETTINGS', 'EXPORT']
const labels = (...args: Parameters<typeof menuFor>) => menuFor(...args).map((item) => item.label)

test('the menu follows the modules', () => {
  expect(labels({ itemKind: 'sherbim', modules: ['terminet'], permissions: owner })).toEqual(
    ['Sot', 'Terminet', 'Shitjet', 'Klientët', 'Shërbimet', 'Raportet', 'Njerëzit', 'Cilësimet'])
  expect(labels({ itemKind: 'mall', modules: ['stoku'], permissions: owner })).toEqual(
    ['Sot', 'Shitjet', 'Klientët', 'Mallrat', 'Stoku', 'Furnitorët', 'Raportet', 'Njerëzit', 'Cilësimet'])
})

test('the menu follows the role', () => {
  expect(labels({ itemKind: 'sherbim', modules: ['terminet'], permissions: ['REPORTS', 'EXPENSES', 'EXPORT'] })).toEqual(
    ['Sot', 'Shërbimet', 'Raportet'])
})

test('money is shown as in the plan', () => {
  expect(formatMoney(2400, 'EUR')).toBe('24,00 €')
  expect(formatMoney(1234505, 'EUR')).toBe('12.345,05 €')
  expect(formatMoney(1030, 'ALL')).toBe('1.030 L')
  expect(formatMoney(0, 'EUR')).toBe('0,00 €')
})

test('money is read without rounding', () => {
  expect(parseMoney('12,50', 'EUR')).toBe(1250)
  expect(parseMoney('12.5', 'EUR')).toBe(1250)
  expect(parseMoney('1.250', 'EUR')).toBe(125000)
  expect(parseMoney('19,99', 'EUR')).toBe(1999)
  expect(parseMoney('1.030', 'ALL')).toBe(1030)
  expect(parseMoney('10,5', 'ALL')).toBeNull()
  expect(parseMoney('-5', 'EUR')).toBeNull()
  expect(parseMoney('abc', 'EUR')).toBeNull()
  expect(parseMoney('', 'ALL')).toBeNull()
})
