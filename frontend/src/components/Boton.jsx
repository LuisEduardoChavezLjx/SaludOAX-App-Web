import { forwardRef, useId } from 'react'
import { Link } from 'react-router-dom'
import { Loader2 } from 'lucide-react'

export const VARIANTES_BOTON = {
  primario: 'border-2 border-primario bg-primario text-white hover:bg-primario-oscuro hover:border-primario-oscuro',
  secundario: 'border-2 border-primario bg-superficie text-primario hover:bg-primario-suave',
  peligro: 'border-2 border-peligro bg-peligro text-white hover:bg-peligro-oscuro hover:border-peligro-oscuro',
  advertencia: 'border-2 border-advertencia bg-advertencia text-white hover:bg-advertencia-oscuro hover:border-advertencia-oscuro',
  neutro: 'border-2 border-borde-control bg-superficie text-texto hover:bg-superficie-alterna',
}

const CLASE_DESHABILITADO = 'border-2 border-dashed border-borde-control bg-superficie-alterna text-texto-suave cursor-not-allowed'

const ANCHOS = {
  auto: '',
  completo: 'w-full',
  movil: 'w-full sm:w-auto',
}

const Boton = forwardRef(function Boton({
  variante = 'primario',
  icono: Icono,
  children,
  cargando = false,
  textoCargando = 'Procesando…',
  disabled = false,
  motivoDeshabilitado,
  ancho = 'auto',
  to,
  type = 'button',
  className = '',
  ...resto
}, ref) {
  const idMotivo = useId()
  const inactivo = disabled || cargando
  const clases = [
    'inline-flex min-h-tactil items-center justify-center gap-2 rounded-lg px-4 py-2 text-base font-bold leading-tight no-underline',
    inactivo && !cargando ? CLASE_DESHABILITADO : VARIANTES_BOTON[variante] || VARIANTES_BOTON.primario,
    cargando ? 'cursor-wait' : '',
    ANCHOS[ancho] ?? '',
    className,
  ].join(' ')

  const contenido = (
    <>
      {cargando
        ? <Loader2 className="h-5 w-5 shrink-0 animate-spin" aria-hidden="true" />
        : Icono && <Icono className="h-5 w-5 shrink-0" aria-hidden="true" />}
      <span>{cargando ? textoCargando : children}</span>
    </>
  )

  if (to && !inactivo) {
    return (
      <Link ref={ref} to={to} className={clases} data-variante={variante} {...resto}>
        {contenido}
      </Link>
    )
  }

  const mostrarMotivo = inactivo && !cargando && motivoDeshabilitado
  const boton = (
    <button
      ref={ref}
      type={type}
      disabled={inactivo}
      aria-busy={cargando || undefined}
      aria-describedby={mostrarMotivo ? idMotivo : undefined}
      className={clases}
      data-variante={variante}
      {...resto}
    >
      {contenido}
    </button>
  )

  if (!mostrarMotivo) return boton

  return (
    <span className={`inline-flex flex-col gap-1 ${ANCHOS[ancho] ?? ''}`}>
      {boton}
      <span id={idMotivo} className="text-sm text-texto-suave">{motivoDeshabilitado}</span>
    </span>
  )
})

export default Boton
