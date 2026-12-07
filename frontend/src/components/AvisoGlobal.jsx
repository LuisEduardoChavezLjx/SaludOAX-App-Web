import { useEffect, useState } from 'react'
import { CircleAlert, TriangleAlert, X } from 'lucide-react'
import { EVENTO_AVISO } from '../api/axiosClient'

export default function AvisoGlobal() {
  const [aviso, setAviso] = useState(null)

  useEffect(() => {
    let temporizador
    const mostrar = (evento) => {
      setAviso(evento.detail)
      clearTimeout(temporizador)
      temporizador = setTimeout(() => setAviso(null), 10000)
    }
    window.addEventListener(EVENTO_AVISO, mostrar)
    return () => {
      window.removeEventListener(EVENTO_AVISO, mostrar)
      clearTimeout(temporizador)
    }
  }, [])

  if (!aviso) return null

  const esConflicto = aviso.estado === 409
  const Icono = esConflicto ? TriangleAlert : CircleAlert
  return (
    <div className="fixed left-3 right-3 top-3 z-50 sm:left-auto sm:w-[28rem]" role="alert">
      <div className={`flex items-start gap-3 rounded-xl border-2 bg-superficie px-4 py-3 shadow-lg ${esConflicto ? 'border-advertencia' : 'border-peligro'}`}>
        <Icono className={`mt-0.5 h-6 w-6 shrink-0 ${esConflicto ? 'text-advertencia' : 'text-peligro'}`} aria-hidden="true" />
        <span className="flex-1 text-base">
          <span className={`block font-bold ${esConflicto ? 'text-advertencia' : 'text-peligro'}`}>
            {esConflicto ? 'No se pudo completar la operación' : 'Acceso denegado'}
          </span>
          <span className="block text-texto">{aviso.mensaje}</span>
        </span>
        <button type="button" onClick={() => setAviso(null)}
                className="inline-flex min-h-tactil shrink-0 items-center gap-1 rounded-lg border-2 border-borde-control px-2 font-bold text-texto hover:bg-superficie-alterna">
          <X className="h-5 w-5" aria-hidden="true" />
          Cerrar
        </button>
      </div>
    </div>
  )
}
