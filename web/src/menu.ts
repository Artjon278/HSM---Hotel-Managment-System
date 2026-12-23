import type { ItemKind, Panel } from './api'

export const ROLES: Record<string, string> = {
  pronar: 'Pronar', menaxher: 'Menaxher', punonjes: 'Punonjës', kontabilist: 'Kontabilist',
}

export interface MenuItem { path: string; label: string; built: boolean }

export function catalogueName(itemKind: ItemKind, modules: string[]): string {
  if (itemKind === 'mall') return 'Mallrat'
  // A salon that also sells shampoo turns on the stock module.
  return modules.includes('stoku') ? 'Shërbimet dhe mallrat' : 'Shërbimet'
}

/** Only what this business has turned on, and only what this person's role allows. */
export function menuFor(panel: Pick<Panel, 'itemKind' | 'modules' | 'permissions'>): MenuItem[] {
  const may = (permission: Panel['permissions'][number]) => panel.permissions.includes(permission)
  const has = (module: string) => panel.modules.includes(module)
  const items: (MenuItem | false)[] = [
    { path: '', label: 'Sot', built: true },
    has('terminet') && may('BOOK') && { path: 'terminet', label: 'Terminet', built: false },
    has('tavolinat') && may('BOOK') && { path: 'tavolinat', label: 'Tavolinat', built: false },
    may('SELL') && { path: 'shitjet', label: 'Shitjet', built: false },
    may('CLIENTS') && { path: 'klientet', label: 'Klientët', built: true },
    { path: 'katalogu', label: catalogueName(panel.itemKind, panel.modules), built: true },
    has('stoku') && may('CATALOG') && { path: 'stoku', label: 'Stoku', built: false },
    has('stoku') && may('CATALOG') && { path: 'furnitoret', label: 'Furnitorët', built: false },
    may('REPORTS') && { path: 'raportet', label: 'Raportet', built: false },
    may('PEOPLE') && { path: 'njerezit', label: 'Njerëzit', built: true },
    may('SETTINGS') && { path: 'cilesimet', label: 'Cilësimet', built: true },
  ]
  return items.filter((item): item is MenuItem => item !== false)
}
