import { useState } from 'react'
import { api, type Item, type ItemKind, type Panel } from '../api'
import { useList } from '../list'
import { catalogueName } from '../menu'
import { formatMoney, parseMoney, plain } from '../money'
import { Dialog, DialogActions, Field, Message, Select, invalid, useSubmit } from '../ui'

export function Catalogue({ panel }: { panel: Panel }) {
  const base = `/businesses/${panel.id}`
  const [editing, setEditing] = useState<Item | 'new'>()
  const { items, error, reload } = useList<Item>(`${base}/items`)
  const mayEdit = panel.permissions.includes('CATALOG')
  const groups = Map.groupBy(items ?? [], (item) => item.category ?? '')

  return (
    <>
      <header className="page-head">
        <h1>{catalogueName(panel.itemKind, panel.modules)}</h1>
        {mayEdit && (
          <button className="button" onClick={() => setEditing('new')}>
            {panel.itemKind === 'sherbim' ? 'Shto shërbim' : 'Shto mall'}
          </button>
        )}
      </header>
      {error && <Message>{error}</Message>}
      {items?.length === 0 && (
        <p className="empty">{panel.itemKind === 'sherbim' ? 'Ende nuk ke shërbime.' : 'Ende nuk ke mallra.'}</p>
      )}
      {[...groups].map(([category, members]) => (
        <section key={category}>
          {groups.size > 1 || category ? <h2>{category || 'Pa kategori'}</h2> : null}
          <ul className="list">
            {members.map((item) => (
              <li key={item.id}>
                <button disabled={!mayEdit} onClick={() => setEditing(item)}>
                  <span>
                    {item.name}
                    {item.durationMinutes && <small>{item.durationMinutes} min</small>}
                    {item.barcode && <small>{item.barcode}</small>}
                  </span>
                  <b>{formatMoney(item.price, panel.currency)}</b>
                </button>
              </li>
            ))}
          </ul>
        </section>
      ))}
      {editing && (
        <ItemDialog panel={panel} base={base} item={editing === 'new' ? undefined : editing}
          onClose={() => setEditing(undefined)} onSaved={() => { setEditing(undefined); reload() }} />
      )}
    </>
  )
}

function ItemDialog({ panel, base, item, onClose, onSaved }: {
  panel: Panel
  base: string
  item?: Item
  onClose: () => void
  onSaved: () => void
}) {
  const [id] = useState(() => item?.id ?? crypto.randomUUID())
  const [kind, setKind] = useState<ItemKind>(item?.kind ?? panel.itemKind)
  const [name, setName] = useState(item?.name ?? '')
  const [category, setCategory] = useState(item?.category ?? '')
  const [price, setPrice] = useState(item ? plain(item.price, panel.currency) : '')
  const [duration, setDuration] = useState(item?.durationMinutes?.toString() ?? '')
  const [barcode, setBarcode] = useState(item?.barcode ?? '')
  const canChooseKind = !item && panel.itemKind === 'sherbim' && panel.modules.includes('stoku')

  const form = useSubmit(async () => {
    const amount = parseMoney(price, panel.currency)
    if (name.trim() && amount === null) {
      throw invalid('price', panel.currency === 'EUR' ? 'Shkruaj një çmim, si 12,50.' : 'Shkruaj një çmim në lekë, si 1200.')
    }
    await api('PUT', `${base}/items/${id}`, {
      kind, name, category, price: amount,
      durationMinutes: kind === 'sherbim' && duration ? Number(duration) : null,
      barcode: kind === 'mall' ? barcode : null,
    })
    onSaved()
  }, ['name', 'category', 'price', 'durationMinutes', 'barcode'])
  const archive = useSubmit(async () => {
    await api('DELETE', `${base}/items/${id}`)
    onSaved()
  })
  const word = kind === 'sherbim' ? 'shërbim' : 'mall'

  return (
    <Dialog title={item ? 'Ndrysho' : `Shto ${word}`} onClose={onClose}>
      <form onSubmit={form.submit} noValidate>
        {canChooseKind && (
          <Select label="Lloji" value={kind} onChange={(value) => setKind(value as ItemKind)}
            options={[{ value: 'sherbim', label: 'Shërbim' }, { value: 'mall', label: 'Mall' }]} />
        )}
        <Field label="Emri" value={name} onChange={setName} error={form.errorFor('name')} />
        <Field label={panel.currency === 'EUR' ? 'Çmimi (€)' : 'Çmimi (L)'} inputMode="decimal" value={price}
          onChange={setPrice} error={form.errorFor('price')} />
        {kind === 'sherbim'
          ? <Field label="Sa minuta zgjat" inputMode="numeric" value={duration} maxLength={4}
              onChange={(value) => setDuration(value.replace(/\D/g, ''))} error={form.errorFor('durationMinutes')} />
          : <Field label="Barkodi" value={barcode} onChange={setBarcode} error={form.errorFor('barcode')} />}
        <Field label="Kategoria" value={category} onChange={setCategory} error={form.errorFor('category')}
          hint="Nëse nuk ekziston, krijohet vetë." />
        {(form.message ?? archive.message) && <Message>{form.message ?? archive.message}</Message>}
        <DialogActions busy={form.busy || archive.busy} onClose={onClose} deleteLabel="Hiq nga lista"
          onDelete={item && (() => void archive.submit())} />
      </form>
    </Dialog>
  )
}
