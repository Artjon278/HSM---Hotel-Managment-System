export type Permission =
  | 'SELL' | 'BOOK' | 'CLIENTS' | 'CATALOG' | 'REFUND' | 'REPORTS' | 'EXPENSES' | 'PEOPLE' | 'SETTINGS' | 'EXPORT'

export type ItemKind = 'mall' | 'sherbim'
export type Currency = 'ALL' | 'EUR'

export interface Module { code: string; name: string; description: string; open: boolean }

export interface BusinessType {
  code: string
  name: string
  open: boolean
  itemKind: ItemKind
  steps: string[]
  /** true: turns on by itself. false: only suggested. */
  modules: Record<string, boolean>
}

export interface SignupOptions {
  productName: string
  trialDays: number
  countries: { code: string; name: string; currency: Currency }[]
  types: BusinessType[]
  modules: Module[]
}

export interface Me {
  name: string
  email: string
  businesses: { id: string; name: string; role: string }[]
}

export interface Panel {
  id: string
  name: string
  country: string
  city: string
  currency: Currency
  type: string
  itemKind: ItemKind
  trialEndsAt: string
  role: string
  permissions: Permission[]
  modules: string[]
  /** done is null when that part is not built yet. */
  steps: { code: string; done: boolean | null }[]
}

export interface Client { id: string; name: string; phone: string | null; email: string | null; notes: string | null }

export interface Item {
  id: string
  kind: ItemKind
  name: string
  category: string | null
  /** Whole number: cents for EUR, lek for ALL. */
  price: number
  durationMinutes: number | null
  barcode: string | null
}

export interface Person { id: string; name: string; role: string; hasAccount: boolean }

export interface Details {
  name: string
  city: string
  taxNumberName: string
  taxNumber: string | null
  taxNumberVerified: boolean
  legalName: string | null
  address: string | null
  vatRegistered: boolean | null
  bankAccount: string | null
}

/** message is in Albanian and ready to show. field names the input it belongs to, if any. */
export class ApiError extends Error {
  constructor(readonly status: number, readonly code: string, readonly field: string | null, message: string) {
    super(message)
  }
}

export async function api<T = void>(method: 'GET' | 'POST' | 'PUT' | 'DELETE', path: string, body?: unknown): Promise<T> {
  let response: Response
  try {
    response = await fetch(`/api/v1${path}`, {
      method,
      headers: body === undefined ? undefined : { 'Content-Type': 'application/json' },
      body: body === undefined ? undefined : JSON.stringify(body),
    })
  } catch {
    throw new ApiError(0, 'offline', null, 'Nuk u lidhëm dot. Kontrollo internetin dhe provo përsëri.')
  }
  const text = await response.text()
  if (response.ok) return (text ? JSON.parse(text) : undefined) as T
  try {
    const error = JSON.parse(text)
    throw new ApiError(response.status, error.code, error.field, error.message)
  } catch (e) {
    if (e instanceof ApiError) throw e
    throw new ApiError(response.status, 'server', null, 'Diçka nuk shkoi. Provo përsëri.')
  }
}
