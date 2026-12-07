import { useEffect, useState } from 'react'
import { EVENTO_AVISO } from '../api/axiosClient'

export default function AvisoGlobal() {
  const [aviso, setAviso] = useState(null)

  useEffect(() => {
    let temporizador
    const mostrar = (evento) => {
      setAviso(evento.detail)
      clearTimeout(temporizador)
      temporizador = setTimeout(() => setAviso(null), 6000)
    }
    window.addEventListener(EVENTO_AVISO, mostrar)
    return () => {
      window.removeEventListener(EVENTO_AVISO, mostrar)
      clearTimeout(temporizador)
    }
  }, [])

  if (!aviso) return null

  const esConflicto = aviso.estado === 409
  return (
    <div className="fixed top-4 right-4 left-4 sm:left-auto sm:w-96 z-50" role="alert">
      <div className={`flex items-start gap-3 rounded-xl border px-4 py-3 text-sm shadow-lg bg-white ${esConflicto ? 'border-moderada text-moderada' : 'border-urgente text-urgente'}`}>
        <span className="flex-1">
          <span className="block font-semibold">{esConflicto ? 'No se pudo completar la operación' : 'Acceso denegado'}</span>
          <span className="block text-ink">{aviso.mensaje}</span>
        </span>
        <button type="button" onClick={() => setAviso(null)} className="text-muted hover:text-ink" aria-label="Cerrar aviso">✕</button>
      </div>
    </div>
  )
}
