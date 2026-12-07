import { useCallback, useEffect, useRef, useState } from 'react'
import { ChevronLeft, ChevronRight } from 'lucide-react'

const PROPORCION_DESPLAZAMIENTO = 0.8
const TOLERANCIA_PX = 2

function prefiereMovimientoReducido() {
  return typeof window !== 'undefined'
    && typeof window.matchMedia === 'function'
    && window.matchMedia('(prefers-reduced-motion: reduce)').matches
}

export default function ContenedorDesplazable({ children, etiqueta, className = '', claseInterior = '' }) {
  const refDesplazable = useRef(null)
  const [puedeAnterior, setPuedeAnterior] = useState(false)
  const [puedeSiguiente, setPuedeSiguiente] = useState(false)

  const recalcular = useCallback(() => {
    const el = refDesplazable.current
    if (!el) return
    const maximo = el.scrollWidth - el.clientWidth
    setPuedeAnterior(el.scrollLeft > TOLERANCIA_PX)
    setPuedeSiguiente(maximo - el.scrollLeft > TOLERANCIA_PX)
  }, [])

  useEffect(() => {
    const el = refDesplazable.current
    if (!el) return undefined
    recalcular()
    el.addEventListener('scroll', recalcular, { passive: true })
    window.addEventListener('resize', recalcular)
    window.addEventListener('orientationchange', recalcular)
    let observador
    if (typeof ResizeObserver !== 'undefined') {
      observador = new ResizeObserver(recalcular)
      observador.observe(el)
      if (el.firstElementChild) observador.observe(el.firstElementChild)
      observador.observe(document.documentElement)
    }
    return () => {
      el.removeEventListener('scroll', recalcular)
      window.removeEventListener('resize', recalcular)
      window.removeEventListener('orientationchange', recalcular)
      if (observador) observador.disconnect()
    }
  }, [recalcular])

  const desplazar = (direccion) => {
    const el = refDesplazable.current
    if (!el) return
    el.scrollBy({
      left: direccion * el.clientWidth * PROPORCION_DESPLAZAMIENTO,
      behavior: prefiereMovimientoReducido() ? 'auto' : 'smooth',
    })
  }

  const claseBoton = 'absolute top-1/2 z-10 -translate-y-1/2 inline-flex min-h-tactil min-w-tactil items-center justify-center rounded-full border-2 border-primario bg-superficie text-primario shadow-md hover:bg-primario-suave'

  return (
    <div className={`relative ${className}`}>
      <div
        ref={refDesplazable}
        role={etiqueta ? 'region' : undefined}
        aria-label={etiqueta}
        tabIndex={etiqueta ? 0 : undefined}
        className={`overflow-x-auto ${claseInterior}`}
        data-testid="area-desplazable"
      >
        {children}
      </div>

      {puedeAnterior && (
        <>
          <div aria-hidden="true" data-testid="sombra-izquierda"
               className="pointer-events-none absolute inset-y-0 left-0 w-10 bg-gradient-to-r from-texto/25 to-transparent" />
          <button type="button" onClick={() => desplazar(-1)} className={`${claseBoton} left-1`}>
            <ChevronLeft className="h-6 w-6" aria-hidden="true" />
            <span className="sr-only">Ver anterior</span>
          </button>
        </>
      )}

      {puedeSiguiente && (
        <>
          <div aria-hidden="true" data-testid="sombra-derecha"
               className="pointer-events-none absolute inset-y-0 right-0 w-10 bg-gradient-to-l from-texto/25 to-transparent" />
          <button type="button" onClick={() => desplazar(1)} className={`${claseBoton} right-1`}>
            <ChevronRight className="h-6 w-6" aria-hidden="true" />
            <span className="sr-only">Ver siguiente</span>
          </button>
        </>
      )}
    </div>
  )
}
