import { CircleCheck, CircleX, Clock, UserCheck } from 'lucide-react'

const ESTADOS = {
  PENDIENTE: { etiqueta: 'Pendiente', icono: Clock, clases: 'border-advertencia bg-advertencia-suave text-advertencia' },
  CONFIRMADA: { etiqueta: 'Confirmada', icono: CircleCheck, clases: 'border-info bg-info-suave text-info' },
  ATENDIDA: { etiqueta: 'Atendida', icono: UserCheck, clases: 'border-exito bg-exito-suave text-exito' },
  CANCELADA: { etiqueta: 'Cancelada', icono: CircleX, clases: 'border-neutro bg-neutro-suave text-neutro' },
}

export const OPCIONES_ESTADO_CITA = Object.entries(ESTADOS).map(([valor, e]) => ({ valor, texto: e.etiqueta }))

export default function EstadoCitaBadge({ estado }) {
  const config = ESTADOS[estado] || { etiqueta: estado, icono: Clock, clases: 'border-neutro bg-neutro-suave text-neutro' }
  const Icono = config.icono
  return (
    <span className={`inline-flex items-center gap-1.5 rounded-lg border px-2 py-1 text-sm font-bold ${config.clases}`}>
      <Icono className="h-4 w-4 shrink-0" aria-hidden="true" />
      {config.etiqueta}
    </span>
  )
}
