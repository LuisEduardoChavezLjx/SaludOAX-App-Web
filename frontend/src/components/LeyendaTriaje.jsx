import { CircleHelp } from 'lucide-react'
import InsigniaTriaje from './InsigniaTriaje'
import { NIVELES_TRIAJE } from '../utilidades/triaje'

export default function LeyendaTriaje({ className = '' }) {
  return (
    <details className={`rounded-xl border border-borde bg-superficie ${className}`}>
      <summary className="flex min-h-tactil cursor-pointer items-center gap-2 px-4 py-2 text-base font-bold text-primario">
        <CircleHelp className="h-5 w-5 shrink-0" aria-hidden="true" />
        ¿Qué significan los colores?
      </summary>
      <ul className="space-y-3 border-t border-borde px-4 py-4">
        {NIVELES_TRIAJE.map((n) => (
          <li key={n.clave} className="flex flex-col gap-1">
            <InsigniaTriaje gravedad={n.clave} completa />
            <span className="text-base text-texto">{n.descripcion}</span>
          </li>
        ))}
      </ul>
      <p className="border-t border-borde px-4 py-3 text-sm text-texto-suave">
        Pasa primero quien tiene el número más bajo. Si dos personas tienen el mismo número, pasa primero quien llegó antes.
      </p>
    </details>
  )
}
