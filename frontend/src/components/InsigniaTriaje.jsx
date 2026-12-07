import { CircleHelp } from 'lucide-react'
import { nivelTriaje } from '../utilidades/triaje'

export default function InsigniaTriaje({ gravedad, completa = false, className = '' }) {
  const nivel = nivelTriaje(gravedad)

  if (!nivel) {
    return (
      <span className={`inline-flex items-center gap-1.5 rounded-md border-2 border-dashed border-borde-control bg-superficie px-2 py-1 text-sm font-bold text-texto-suave ${className}`}>
        <CircleHelp className="h-4 w-4 shrink-0" aria-hidden="true" />
        Sin estimar
      </span>
    )
  }

  const Icono = nivel.icono
  return (
    <span
      className={`inline-flex items-center gap-1.5 rounded-md border-2 px-2 py-1 text-sm font-bold ${nivel.clases} ${className}`}
      data-nivel={nivel.nivel}
    >
      <span className="sr-only">Nivel de triaje </span>
      <span className="tabular-nums">{nivel.nivel}</span>
      <Icono className="h-4 w-4 shrink-0" aria-hidden="true" />
      <span>{completa ? nivel.etiqueta : nivel.nombre}</span>
    </span>
  )
}
