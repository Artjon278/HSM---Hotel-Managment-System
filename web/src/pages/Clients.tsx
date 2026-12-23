import { useState } from 'react'
import { api, type Client } from '../api'
import { useList } from '../list'
import { Dialog, DialogActions, Field, Message, useSubmit } from '../ui'

export function Clients({ base }: { base: string }) {
  const [search, setSearch] = useState('')
  const [editing, setEditing] = useState<Client | 'new'>()
  const { items, error, reload } = useList<Client>(`${base}/clients?q=${encodeURIComponent(search)}`)

  return (
    <>
      <header className="page-head">
        <h1>Klientët</h1>
        <button className="button" onClick={() => setEditing('new')}>Shto klient</button>
      </header>
      <input type="search" className="search" aria-label="Kërko klient" placeholder="Kërko me emër ose telefon"
        value={search} onChange={(e) => setSearch(e.target.value)} />
      {error && <Message>{error}</Message>}
      {items?.length === 0 && (
        <p className="empty">{search ? 'Asnjë klient nuk përputhet me kërkimin.' : 'Ende nuk ke klientë. Shto të parin.'}</p>
      )}
      <ul className="list">
        {items?.map((client) => (
          <li key={client.id}>
            <button onClick={() => setEditing(client)}>
              <span>{client.name}{client.notes && <small>{client.notes}</small>}</span>
              <b>{client.phone ?? client.email}</b>
            </button>
          </li>
        ))}
      </ul>
      {editing && (
        <ClientDialog base={base} client={editing === 'new' ? undefined : editing}
          onClose={() => setEditing(undefined)} onSaved={() => { setEditing(undefined); reload() }} />
      )}
    </>
  )
}

function ClientDialog({ base, client, onClose, onSaved }: {
  base: string
  client?: Client
  onClose: () => void
  onSaved: () => void
}) {
  const [id] = useState(() => client?.id ?? crypto.randomUUID())
  const [name, setName] = useState(client?.name ?? '')
  const [phone, setPhone] = useState(client?.phone ?? '')
  const [email, setEmail] = useState(client?.email ?? '')
  const [notes, setNotes] = useState(client?.notes ?? '')
  const form = useSubmit(async () => {
    // An empty string is not a valid email address, so an empty field is sent as nothing.
    await api('PUT', `${base}/clients/${id}`, { name, phone, email: email.trim() || null, notes })
    onSaved()
  }, ['name', 'phone', 'email', 'notes'])
  const remove = useSubmit(async () => {
    await api('DELETE', `${base}/clients/${id}`)
    onSaved()
  })
  return (
    <Dialog title={client ? 'Ndrysho klientin' : 'Klient i ri'} onClose={onClose}>
      <form onSubmit={form.submit} noValidate>
        <Field label="Emri" value={name} onChange={setName} error={form.errorFor('name')} />
        <Field label="Telefoni" type="tel" value={phone} onChange={setPhone} error={form.errorFor('phone')} />
        <Field label="Email" type="email" value={email} onChange={setEmail} error={form.errorFor('email')} />
        <Field label="Shënime" value={notes} onChange={setNotes} error={form.errorFor('notes')} />
        {(form.message ?? remove.message) && <Message>{form.message ?? remove.message}</Message>}
        <DialogActions busy={form.busy || remove.busy} onClose={onClose} deleteLabel="Fshi"
          onDelete={client && (() => void remove.submit())} />
      </form>
    </Dialog>
  )
}
