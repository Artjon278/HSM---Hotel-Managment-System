import type { ItemKind } from './api'

/** The first steps of each business type: what to say and where they lead. */
export function stepText(code: string, itemKind: ItemKind): { label: string; path: string } {
  switch (code) {
    case 'artikulli':
      return { label: itemKind === 'sherbim' ? 'Shto shërbimin e parë' : 'Shto mallin e parë', path: 'katalogu' }
    case 'punonjesi': return { label: 'Shto një punonjës', path: 'njerezit' }
    case 'klienti': return { label: 'Shto klientin e parë', path: 'klientet' }
    case 'termini': return { label: 'Cakto terminin e parë', path: 'terminet' }
    case 'shitja': return { label: 'Bëj shitjen e parë', path: 'shitjet' }
    case 'tavolina': return { label: 'Shto tavolinat', path: 'tavolinat' }
    case 'puna': return { label: 'Hap punën e parë', path: 'punet' }
    case 'abonimi': return { label: 'Shto abonimin e parë', path: 'abonimet' }
    case 'qiraja': return { label: 'Shto çfarë jep me qira', path: 'qiraja' }
    default: return { label: code, path: '' }
  }
}
