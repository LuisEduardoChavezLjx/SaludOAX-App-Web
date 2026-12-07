import { useState } from 'react'
import { TAMANOS_LETRA, leerTamanoLetra, aplicarTamanoLetra } from '../utilidades/tamanoLetra'

export default function ControlTamanoLetra({ className = '' }) {
  const [actual, setActual] = useState(leerTamanoLetra)

  const elegir = (clave) => setActual(aplicarTamanoLetra(clave))

  return (
    <div role="group" aria-labelledby="titulo-tamano-letra" className={`flex items-center gap-2 ${className}`}>
      <span id="titulo-tamano-letra" className="text-sm font-bold text-texto">Tamaño de letra</span>
      <div className="flex gap-2">
        {TAMANOS_LETRA.map((t) => {
          const activo = actual === t.clave
          return (
            <button
              key={t.clave}
              type="button"
              aria-pressed={activo}
              title={`Letra ${t.etiqueta}`}
              onClick={() => elegir(t.clave)}
              className={`min-h-tactil min-w-tactil rounded-lg border-2 px-2 font-bold leading-none ${
                activo
                  ? 'border-primario bg-primario text-white'
                  : 'border-borde-control bg-superficie text-texto hover:bg-primario-suave'
              }`}
            >
              {t.clave}
              <span className="sr-only"> letra {t.etiqueta}</span>
            </button>
          )
        })}
      </div>
    </div>
  )
}
