import { useState } from 'react'
import { Link, Navigate } from 'react-router'
import { api } from '../api'
import { useSession } from '../session'
import { Field, Message, useSubmit } from '../ui'

export function SignIn() {
  const { me, options, refresh } = useSession()
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const form = useSubmit(async () => {
    await api('POST', '/session', { email, password })
    await refresh()
  }, ['email', 'password'])

  if (me) return <Navigate to="/" replace />
  return (
    <main className="signup">
      <p className="brand">{options.productName}</p>
      <form className="card" onSubmit={form.submit} noValidate>
        <h1>Hyr në llogari</h1>
        <Field label="Email" type="email" autoComplete="email" autoFocus value={email} onChange={setEmail}
          error={form.errorFor('email')} />
        <Field label="Fjalëkalimi" type="password" autoComplete="current-password" value={password}
          onChange={setPassword} error={form.errorFor('password')} />
        {form.message && <Message>{form.message}</Message>}
        <button className="button wide" disabled={form.busy}>Hyr</button>
      </form>
      <p>Nuk ke llogari? <Link to="/regjistrohu">Regjistro biznesin</Link></p>
    </main>
  )
}
