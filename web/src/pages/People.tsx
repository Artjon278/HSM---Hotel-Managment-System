import { useState } from 'react'
import { api, type Person } from '../api'
import { useList } from '../list'
import { ROLES } from '../menu'
import { Dialog, DialogActions, Field, Message, useSubmit } from '../ui'

export function People({ base }: { base: string }) {
  const [editing, setEditing] = useState<Person | 'new'>()
  const { items, error, reload } = useList<Person>(`${base}/people`)
  return (
    <>
      <header className="page-head">
        <h1>Njerëzit</h1>
        <button className="button" onClick={() => setEditing('new')}>Shto punonjës</button>
      </header>
      {error && <Message>{error}</Message>}
      <ul className="list">
        {items?.map((person) => (
          <li key={person.id}>
            <button disabled={person.role === 'pronar'} onClick={() => setEditing(person)}>
              <span>{person.name}{!person.hasAccount && <small>Pa llogari</small>}</span>
              <b>{ROLES[person.role]}</b>
            </button>
          </li>
        ))}
      </ul>
      <p className="empty">Punonjësit nuk hyjnë ende vetë në sistem. Hyrja me PIN dhe ftesat me email vijnë më pas.</p>
      {editing && (
        <PersonDialog base={base} person={editing === 'new' ? undefined : editing}
          onClose={() => setEditing(undefined)} onSaved={() => { setEditing(undefined); reload() }} />
      )}
    </>
  )
}

function PersonDialog({ base, person, onClose, onSaved }: {
  base: string
  person?: Person
  onClose: () => void
  onSaved: () => void
}) {
  const [id] = useState(() => person?.id ?? crypto.randomUUID())
  const [name, setName] = useState(person?.name ?? '')
  const form = useSubmit(async () => {
    await api('PUT', `${base}/people/${id}`, { name })
    onSaved()
  }, ['name'])
  const remove = useSubmit(async () => {
    await api('DELETE', `${base}/people/${id}`)
    onSaved()
  })
  return (
    <Dialog title={person ? 'Ndrysho punonjësin' : 'Punonjës i ri'} onClose={onClose}>
      <form onSubmit={form.submit} noValidate>
        <Field label="Emri" value={name} onChange={setName} error={form.errorFor('name')} />
        {(form.message ?? remove.message) && <Message>{form.message ?? remove.message}</Message>}
        <DialogActions busy={form.busy || remove.busy} onClose={onClose} deleteLabel="Hiq nga biznesi"
          onDelete={person && (() => void remove.submit())} />
      </form>
    </Dialog>
  )
}
