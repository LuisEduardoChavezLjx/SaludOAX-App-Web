import { useEffect, useId, useRef } from 'react'
import { X } from 'lucide-react'

const SELECTOR_ENFOCABLES = 'a[href], button:not([disabled]), input:not([disabled]), select:not([disabled]), textarea:not([disabled]), [tabindex]:not([tabindex="-1"])'

export default function Modal({
  abierto,
  onCerrar,
  titulo,
  descripcion,
  rol = 'dialog',
  refFocoInicial,
  anchoMaximo = 'max-w-xl',
  pie,
  children,
}) {
  const idTitulo = useId()
  const idDescripcion = useId()
  const refPanel = useRef(null)
  const refCerrar = useRef(onCerrar)
  refCerrar.current = onCerrar

  useEffect(() => {
    if (!abierto) return undefined
    const previo = document.activeElement
    const overflowPrevio = document.body.style.overflow
    document.body.style.overflow = 'hidden'

    const panel = refPanel.current
    const enfocables = () => Array.from(panel?.querySelectorAll(SELECTOR_ENFOCABLES) || [])
    const inicial = refFocoInicial?.current || enfocables()[0] || panel
    inicial?.focus()

    const alTeclear = (evento) => {
      if (evento.key === 'Escape') {
        evento.stopPropagation()
        refCerrar.current?.()
        return
      }
      if (evento.key !== 'Tab') return
      const lista = enfocables()
      if (lista.length === 0) {
        evento.preventDefault()
        return
      }
      const primero = lista[0]
      const ultimo = lista[lista.length - 1]
      if (evento.shiftKey && document.activeElement === primero) {
        evento.preventDefault()
        ultimo.focus()
      } else if (!evento.shiftKey && document.activeElement === ultimo) {
        evento.preventDefault()
        primero.focus()
      }
    }

    document.addEventListener('keydown', alTeclear)
    return () => {
      document.removeEventListener('keydown', alTeclear)
      document.body.style.overflow = overflowPrevio
      if (previo && typeof previo.focus === 'function') previo.focus()
    }
  }, [abierto, refFocoInicial])

  if (!abierto) return null

  return (
    <div className="fixed inset-0 z-50 flex items-end justify-center bg-texto/60 p-0 sm:items-center sm:p-4">
      <div
        ref={refPanel}
        role={rol}
        aria-modal="true"
        aria-labelledby={idTitulo}
        aria-describedby={descripcion ? idDescripcion : undefined}
        tabIndex={-1}
        className={`flex max-h-[95dvh] w-full ${anchoMaximo} flex-col rounded-t-2xl bg-superficie shadow-xl sm:rounded-2xl`}
      >
        <div className="flex items-start justify-between gap-4 border-b border-borde px-4 py-4 sm:px-6">
          <div className="min-w-0">
            <h2 id={idTitulo} className="text-xl font-bold">{titulo}</h2>
            {descripcion && <p id={idDescripcion} className="mt-2 text-base text-texto">{descripcion}</p>}
          </div>
          <button
            type="button"
            onClick={onCerrar}
            aria-label="Cerrar"
            className="inline-flex min-h-tactil min-w-tactil shrink-0 items-center justify-center rounded-lg text-texto hover:bg-superficie-alterna"
          >
            <X className="h-6 w-6" aria-hidden="true" />
          </button>
        </div>
        {children && <div className="overflow-y-auto px-4 py-4 sm:px-6">{children}</div>}
        {pie && (
          <div className="flex flex-col-reverse gap-3 border-t border-borde px-4 py-4 sm:flex-row sm:justify-end sm:px-6">
            {pie}
          </div>
        )}
      </div>
    </div>
  )
}
