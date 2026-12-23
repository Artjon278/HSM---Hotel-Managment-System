import { useEffect, useState } from 'react'
import { api, type Details, type Panel } from '../api'
import { useSession } from '../session'
import { Field, Message, Select, useSubmit } from '../ui'
import { ModuleSwitch, toggled } from './Signup'

export function Settings({ panel, onSaved }: { panel: Panel; onSaved: () => Promise<void> }) {
  const [details, setDetails] = useState<Details>()
  const [error, setError] = useState('')
  useEffect(() => {
    api<Details>('GET', `/businesses/${panel.id}/details`).then(setDetails, (e: Error) => setError(e.message))
  }, [panel.id])
  return (
    <>
      <h1>Cilësimet</h1>
      <ModuleSettings panel={panel} onSaved={onSaved} />
      {error && <Message>{error}</Message>}
      {details && <DetailsForm businessId={panel.id} initial={details} onSaved={onSaved} />}
    </>
  )
}

function ModuleSettings({ panel, onSaved }: { panel: Panel; onSaved: () => Promise<void> }) {
  const { options } = useSession()
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  async function toggle(code: string) {
    if (busy) return
    setBusy(true)
    setError('')
    try {
      await api('PUT', `/businesses/${panel.id}/modules`, { modules: toggled(panel.modules, code) })
      await onSaved()
    } catch (e) {
      setError((e as Error).message)
    } finally {
      setBusy(false)
    }
  }

  return (
    <section className="settings">
      <h2>Modulet</h2>
      <p>Kur fik një modul, ai hiqet nga menuja. Të dhënat e tij ruhen.</p>
      <ul className="switches">
        {options.modules.filter((module) => module.open).map((module) => (
          <li key={module.code}>
            <ModuleSwitch name={module.name} description={module.description} on={panel.modules.includes(module.code)}
              onToggle={() => void toggle(module.code)} />
          </li>
        ))}
      </ul>
      {error && <Message>{error}</Message>}
    </section>
  )
}

function DetailsForm({ businessId, initial, onSaved }: {
  businessId: string
  initial: Details
  onSaved: () => Promise<void>
}) {
  const [values, setValues] = useState(initial)
  const [saved, setSaved] = useState(false)
  const set = (field: keyof Details) => (value: string) => { setSaved(false); setValues({ ...values, [field]: value }) }
  const form = useSubmit(async () => {
    setSaved(false)
    const { name, city, taxNumber, legalName, address, vatRegistered, bankAccount } = values
    setValues(await api<Details>('PUT', `/businesses/${businessId}/details`,
      { name, city, taxNumber, legalName, address, vatRegistered, bankAccount }))
    await onSaved()
    setSaved(true)
  }, ['name', 'city', 'taxNumber', 'legalName', 'address', 'bankAccount'])

  return (
    <form className="settings" onSubmit={form.submit} noValidate>
      <h2>Të dhënat e biznesit</h2>
      <Field label="Emri i biznesit" value={values.name} onChange={set('name')} error={form.errorFor('name')} />
      <Field label="Qyteti" value={values.city} onChange={set('city')} error={form.errorFor('city')} />
      <h2>Për faturat</h2>
      <p>Këto duhen para faturës së parë. Mund t'i plotësosh më vonë.</p>
      <Field label={values.taxNumberName} value={values.taxNumber ?? ''} onChange={set('taxNumber')}
        error={form.errorFor('taxNumber')}
        hint={values.taxNumber ? (values.taxNumberVerified ? 'I verifikuar.' : 'I paverifikuar.') : undefined} />
      <Field label="Emri ligjor" value={values.legalName ?? ''} onChange={set('legalName')} error={form.errorFor('legalName')} />
      <Field label="Adresa" value={values.address ?? ''} onChange={set('address')} error={form.errorFor('address')} />
      <Select label="A është në TVSH?" value={values.vatRegistered === null ? '' : String(values.vatRegistered)}
        onChange={(value) => { setSaved(false); setValues({ ...values, vatRegistered: value === 'true' }) }}
        options={[{ value: 'true', label: 'Po' }, { value: 'false', label: 'Jo' }]} />
      <Field label="Llogaria bankare" value={values.bankAccount ?? ''} onChange={set('bankAccount')}
        error={form.errorFor('bankAccount')} />
      {form.message && <Message>{form.message}</Message>}
      <div className="row">
        <button className="button" disabled={form.busy}>Ruaj</button>
        {saved && <p role="status">U ruajt.</p>}
      </div>
    </form>
  )
}
