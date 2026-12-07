import { CircleAlert, CircleCheck, Info, TriangleAlert } from 'lucide-react'

const TIPOS = {
  error: { icono: CircleAlert, clases: 'border-peligro bg-peligro-suave text-peligro', rol: 'alert', titulo: 'Error' },
  exito: { icono: CircleCheck, clases: 'border-exito bg-exito-suave text-exito', rol: 'status', titulo: 'Listo' },
  advertencia: { icono: TriangleAlert, clases: 'border-advertencia bg-advertencia-suave text-advertencia', rol: 'status', titulo: 'Atención' },
  info: { icono: Info, clases: 'border-info bg-info-suave text-info', rol: 'status', titulo: 'Información' },
}

export default function Alerta({ tipo = 'info', titulo, children, className = '' }) {
  const config = TIPOS[tipo] || TIPOS.info
  const Icono = config.icono
  return (
    <div role={config.rol} className={`flex items-start gap-3 rounded-xl border-2 px-4 py-3 ${config.clases} ${className}`}>
      <Icono className="mt-0.5 h-6 w-6 shrink-0" aria-hidden="true" />
      <div className="min-w-0 text-base">
        <p className="font-bold">{titulo || config.titulo}</p>
        {children && <div className="text-texto">{children}</div>}
      </div>
    </div>
  )
}
