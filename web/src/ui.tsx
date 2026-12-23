import { useEffect, useId, useRef, useState, type FormEvent, type InputHTMLAttributes, type ReactNode } from 'react'
import { ApiError } from './api'

export function Message({ children }: { children: ReactNode }) {
  return <p className="message" role="alert">{children}</p>
}

interface FieldProps extends Omit<InputHTMLAttributes<HTMLInputElement>, 'onChange'> {
  label: string
  value: string
  onChange: (value: string) => void
  error?: string
  hint?: string
}

export function Field({ label, onChange, error, hint, ...input }: FieldProps) {
  const id = useId()
  return (
    <div className="field">
      <label htmlFor={id}>{label}</label>
      <input
        {...input}
        id={id}
        onChange={(e) => onChange(e.target.value)}
        aria-invalid={error ? true : undefined}
        aria-describedby={error || hint ? `${id}-note` : undefined}
      />
      {(error || hint) && <p id={`${id}-note`} className={error ? 'note error' : 'note'}>{error || hint}</p>}
    </div>
  )
}

interface SelectProps {
  label: string
  value: string
  onChange: (value: string) => void
  options: { value: string; label: string; disabled?: boolean }[]
  error?: string
}

export function Select({ label, value, onChange, options, error }: SelectProps) {
  const id = useId()
  return (
    <div className="field">
      <label htmlFor={id}>{label}</label>
      <select id={id} value={value} onChange={(e) => onChange(e.target.value)}
        aria-invalid={error ? true : undefined} aria-describedby={error ? `${id}-note` : undefined}>
        <option value="" disabled>Zgjidh</option>
        {options.map((option) => (
          <option key={option.value} value={option.value} disabled={option.disabled}>{option.label}</option>
        ))}
      </select>
      {error && <p id={`${id}-note`} className="note error">{error}</p>}
    </div>
  )
}

/** Runs one request at a time, and keeps its error next to the field it belongs to. */
export function useSubmit(action: () => Promise<void>, fields: string[] = []) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<ApiError | null>(null)
  const ownField = error?.field && fields.includes(error.field) ? error.field : null

  async function submit(event?: FormEvent) {
    event?.preventDefault()
    if (busy) return
    setBusy(true)
    setError(null)
    try {
      await action()
    } catch (e) {
      setError(e instanceof ApiError ? e : new ApiError(0, 'unknown', null, 'Diçka nuk shkoi. Provo përsëri.'))
      if (!(e instanceof ApiError)) console.error(e)
    } finally {
      setBusy(false)
    }
  }

  return {
    busy,
    submit,
    setError,
    errorFor: (field: string) => (ownField === field ? error!.message : undefined),
    message: error && !ownField ? error.message : undefined,
  }
}

export function invalid(field: string, message: string): ApiError {
  return new ApiError(400, 'invalid', field, message)
}

export function Dialog({ title, onClose, children }: { title: string; onClose: () => void; children: ReactNode }) {
  const ref = useRef<HTMLDialogElement>(null)
  const id = useId()
  useEffect(() => {
    const dialog = ref.current!
    dialog.showModal()
    return () => dialog.close()
  }, [])
  return (
    <dialog ref={ref} aria-labelledby={id} onCancel={(e) => { e.preventDefault(); onClose() }}>
      <h2 id={id}>{title}</h2>
      {children}
    </dialog>
  )
}

/** A row of buttons where deleting needs a second click. */
export function DialogActions({ busy, onClose, onDelete, deleteLabel }: {
  busy: boolean
  onClose: () => void
  onDelete?: () => void
  deleteLabel?: string
}) {
  const [sure, setSure] = useState(false)
  return (
    <div className="actions">
      {onDelete && (
        <button type="button" className="button danger" disabled={busy} onClick={() => (sure ? onDelete() : setSure(true))}>
          {sure ? 'Kliko përsëri për ta konfirmuar' : deleteLabel}
        </button>
      )}
      <span className="grow" />
      <button type="button" className="button quiet" onClick={onClose}>Anulo</button>
      <button className="button" disabled={busy}>Ruaj</button>
    </div>
  )
}
