import { useEffect, useRef, useState, type ReactNode } from 'react'
import { Link, useNavigate } from 'react-router'
import { api, type BusinessType } from '../api'
import { useSession } from '../session'
import { stepText } from '../steps'
import { Field, Message, Select, invalid, useSubmit } from '../ui'

const STEPS = ['Llogaria', 'Biznesi', 'Si punon?', 'Gati']
/** Part of the core, so always on. Shown so the owner sees what they get. */
const CORE = ['Shitjet', 'Klientët']

interface Draft { name: string; country: string; city: string; type: string; modules: string[] }

export function Signup() {
  const { me, options, refresh } = useSession()
  const [step, setStep] = useState(me ? 1 : 0)
  const [draft, setDraft] = useState<Draft>({ name: '', country: '', city: '', type: '', modules: [] })
  // Made once here, so pressing the button twice still creates one business.
  const [businessId] = useState(() => crypto.randomUUID())
  const type = options.types.find((candidate) => candidate.code === draft.type)

  return (
    <main className="signup">
      <p className="brand">{options.productName}</p>
      <ol className="progress" aria-label="Hapat e regjistrimit">
        {STEPS.map((label, i) => (
          <li key={label} className={i < step ? 'done' : undefined} aria-current={i === step ? 'step' : undefined}>
            <span>{i + 1}. {label}</span>
          </li>
        ))}
      </ol>
      {step === 0 && <Account onDone={async () => { await refresh(); setStep(1) }} />}
      {step === 1 && <Business draft={draft} onChange={setDraft} onDone={() => setStep(2)} />}
      {step === 2 && (
        <Modules draft={draft} type={type!} businessId={businessId} onChange={setDraft} onBack={() => setStep(1)}
          onDone={async () => { await refresh(); setStep(3) }} />
      )}
      {step === 3 && <Ready type={type!} businessId={businessId} />}
      {step === 0 && <p>Ke llogari? <Link to="/hyr">Hyr</Link></p>}
      {step === 1 && me!.businesses.length > 0 && <p><Link to="/">Kthehu te paneli</Link></p>}
    </main>
  )
}

/** The focus moves to the title when the step changes, so a screen reader reads it. */
function Title({ children }: { children: ReactNode }) {
  const ref = useRef<HTMLHeadingElement>(null)
  useEffect(() => ref.current!.focus(), [])
  return <h1 ref={ref} tabIndex={-1}>{children}</h1>
}

function Account({ onDone }: { onDone: () => Promise<void> }) {
  const [name, setName] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [code, setCode] = useState('')
  const [registrationId, setRegistrationId] = useState('')
  const [resent, setResent] = useState(false)

  async function sendCode() {
    const id = crypto.randomUUID()
    await api('POST', '/registrations', { id, name, email, password })
    setRegistrationId(id)
    setCode('')
  }

  const account = useSubmit(sendCode, ['name', 'email', 'password'])
  const confirm = useSubmit(async () => {
    await api('POST', '/registrations/confirm', { id: registrationId, code })
    await onDone()
  }, ['code'])
  const resend = useSubmit(async () => {
    setResent(false)
    await sendCode()
    confirm.setError(null)
    setResent(true)
  })

  if (!registrationId) {
    return (
      <form className="card" onSubmit={account.submit} noValidate>
        <Title>Llogaria</Title>
        <Field label="Emri yt" autoComplete="name" value={name} onChange={setName} error={account.errorFor('name')} />
        <Field label="Email" type="email" autoComplete="email" value={email} onChange={setEmail}
          error={account.errorFor('email')} />
        <Field label="Fjalëkalimi" type="password" autoComplete="new-password" value={password} onChange={setPassword}
          error={account.errorFor('password')} hint="Të paktën 8 shenja." />
        {account.message && <Message>{account.message}</Message>}
        <button className="button wide" disabled={account.busy}>Vazhdo</button>
      </form>
    )
  }
  return (
    <form key="code" className="card" onSubmit={confirm.submit} noValidate>
      <Title>Konfirmo email-in</Title>
      <p>Dërguam një kod me 6 shifra te <strong>{email}</strong>. Vlen 15 minuta.</p>
      <Field label="Kodi" inputMode="numeric" autoComplete="one-time-code" maxLength={6} className="code" value={code}
        onChange={(value) => setCode(value.replace(/\D/g, ''))} error={confirm.errorFor('code')} />
      {confirm.message && <Message>{confirm.message}</Message>}
      {resend.message && <Message>{resend.message}</Message>}
      {resent && <p role="status">Dërguam një kod të ri.</p>}
      <button className="button wide" disabled={confirm.busy || code.length !== 6}>Konfirmo</button>
      <div className="row">
        <button type="button" className="link" onClick={() => setRegistrationId('')}>Ndrysho email-in</button>
        <button type="button" className="link" disabled={resend.busy} onClick={() => void resend.submit()}>
          Dërgo kod të ri
        </button>
      </div>
    </form>
  )
}

function Business({ draft, onChange, onDone }: { draft: Draft; onChange: (draft: Draft) => void; onDone: () => void }) {
  const { options } = useSession()
  const form = useSubmit(async () => {
    if (!draft.name.trim()) throw invalid('name', 'Shkruaj emrin e biznesit.')
    if (!draft.country) throw invalid('country', 'Zgjidh vendin.')
    if (!draft.city.trim()) throw invalid('city', 'Shkruaj qytetin.')
    if (!draft.type) throw invalid('type', 'Zgjidh llojin e biznesit.')
    onDone()
  }, ['name', 'country', 'city', 'type'])
  const country = options.countries.find((candidate) => candidate.code === draft.country)

  function chooseType(code: string) {
    const type = options.types.find((candidate) => candidate.code === code)!
    const modules = Object.keys(type.modules).filter((module) => type.modules[module])
    onChange({ ...draft, type: code, modules })
  }

  return (
    <form className="card" onSubmit={form.submit} noValidate>
      <Title>Biznesi</Title>
      <Field label="Emri i biznesit" autoComplete="organization" maxLength={120} value={draft.name}
        onChange={(name) => onChange({ ...draft, name })} error={form.errorFor('name')} />
      <Select label="Vendi" value={draft.country} onChange={(value) => onChange({ ...draft, country: value })}
        error={form.errorFor('country')}
        options={options.countries.map(({ code, name }) => ({ value: code, label: name }))} />
      <Field label="Qyteti" autoComplete="address-level2" maxLength={80} value={draft.city}
        onChange={(city) => onChange({ ...draft, city })} error={form.errorFor('city')} />
      <Select label="Lloji i biznesit" value={draft.type} onChange={chooseType} error={form.errorFor('type')}
        options={options.types.map(({ code, name, open }) => (
          { value: code, label: open ? name : `${name} (së shpejti)`, disabled: !open }))} />
      {country && <p>Monedha: <strong>{country.currency === 'EUR' ? 'Euro (€)' : 'Lekë (L)'}</strong></p>}
      <button className="button wide">Vazhdo</button>
    </form>
  )
}

function Modules({ draft, type, businessId, onChange, onBack, onDone }: {
  draft: Draft
  type: BusinessType
  businessId: string
  onChange: (draft: Draft) => void
  onBack: () => void
  onDone: () => Promise<void>
}) {
  const { options } = useSession()
  const form = useSubmit(async () => {
    await api('POST', '/businesses', { id: businessId, ...draft })
    await onDone()
  })
  return (
    <form className="card" onSubmit={form.submit}>
      <Title>Si punon?</Title>
      <p>I zgjodhëm sipas llojit të biznesit. Mund t'i ndryshosh kur të duash.</p>
      <ul className="switches">
        {CORE.map((name) => (
          <li key={name}><span className="switch on fixed">{name}<b>gjithmonë</b></span></li>
        ))}
        {options.modules.filter((module) => module.open).map((module) => (
          <li key={module.code}>
            <ModuleSwitch name={module.name}
              description={type.modules[module.code] === false ? `${module.description}. E sugjerojmë.` : module.description}
              on={draft.modules.includes(module.code)}
              onToggle={() => onChange({ ...draft, modules: toggled(draft.modules, module.code) })} />
          </li>
        ))}
      </ul>
      {form.message && <Message>{form.message}</Message>}
      <button className="button wide" disabled={form.busy}>Krijo biznesin</button>
      <button type="button" className="link" onClick={onBack}>Kthehu</button>
    </form>
  )
}

export function toggled(list: string[], code: string): string[] {
  return list.includes(code) ? list.filter((item) => item !== code) : [...list, code]
}

export function ModuleSwitch({ name, description, on, onToggle }: {
  name: string
  description: string
  on: boolean
  onToggle: () => void
}) {
  return (
    <button type="button" role="switch" aria-checked={on} className={on ? 'switch on' : 'switch'} onClick={onToggle}>
      <span>{name}<small>{description}</small></span>
      <b aria-hidden="true">{on ? 'po' : 'jo'}</b>
    </button>
  )
}

function Ready({ type, businessId }: { type: BusinessType; businessId: string }) {
  const { options } = useSession()
  const navigate = useNavigate()
  return (
    <section className="card">
      <Title>Gati</Title>
      <p>Prova falas nisi dhe zgjat {options.trialDays} ditë. Tre hapa për të nisur:</p>
      <ol className="first-steps">
        {type.steps.map((code) => <li key={code}>{stepText(code, type.itemKind).label}</li>)}
      </ol>
      <button className="button wide" onClick={() => navigate(`/b/${businessId}`)}>Hap panelin</button>
    </section>
  )
}
