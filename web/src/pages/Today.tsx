import { Link } from 'react-router'
import type { Panel } from '../api'
import { stepText } from '../steps'

export function Today({ panel, base }: { panel: Panel; base: string }) {
  const next = panel.steps.find((step) => step.done === false)
  return (
    <>
      <h1>Sot</h1>
      <section className="highlight">
        <h2>{next ? 'Tre hapa për të nisur' : 'Biznesi yt është gati'}</h2>
        <ol className="first-steps">
          {panel.steps.map((step) => {
            const { label, path } = stepText(step.code, panel.itemKind)
            return (
              <li key={step.code} className={step.done ? 'done' : undefined}>
                {step.done === false ? <Link to={`${base}/${path}`}>{label}</Link> : <span>{label}</span>}
                <b>{step.done ? 'u bë' : step.done === null ? 'së shpejti' : ''}</b>
              </li>
            )
          })}
        </ol>
      </section>
      <p className="empty">Kur të hapen shitjet, këtu do të shohësh arkën e ditës.</p>
    </>
  )
}
