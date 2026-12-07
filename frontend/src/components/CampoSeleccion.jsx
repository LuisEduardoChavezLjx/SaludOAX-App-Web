import { useId } from 'react'
import { ChevronDown } from 'lucide-react'

export function validarSeleccion(valor, instruccion) {
  return valor === undefined || valor === null || String(valor) === '' ? instruccion : ''
}

export default function CampoSeleccion({
  id,
  name,
  etiqueta,
  instruccion,
  opciones = [],
  valor,
  onCambio,
  error,
  ayuda,
  deshabilitado = false,
  textoDeshabilitado,
  cargando = false,
  textoCargando = 'Consultando…',
  textoSinOpciones = 'No hay opciones disponibles',
  icono: Icono,
  className = '',
}) {
  const idGenerado = useId()
  const idCampo = id || idGenerado
  const idError = `${idCampo}-error`
  const idAyuda = `${idCampo}-ayuda`
  const sinOpciones = !deshabilitado && !cargando && opciones.length === 0
  const inactivo = deshabilitado || cargando || sinOpciones

  let textoPrimeraOpcion = instruccion
  if (deshabilitado && textoDeshabilitado) textoPrimeraOpcion = textoDeshabilitado
  else if (cargando) textoPrimeraOpcion = textoCargando
  else if (sinOpciones) textoPrimeraOpcion = textoSinOpciones

  const describidoPor = [error ? idError : null, ayuda ? idAyuda : null].filter(Boolean).join(' ') || undefined

  return (
    <div className={className}>
      <label htmlFor={idCampo} className="mb-1.5 block text-base font-bold text-texto">{etiqueta}</label>
      <div className="relative">
        {Icono && (
          <Icono className="pointer-events-none absolute left-3 top-1/2 h-5 w-5 -translate-y-1/2 text-texto-suave" aria-hidden="true" />
        )}
        <select
          id={idCampo}
          name={name}
          value={inactivo ? '' : (valor ?? '')}
          onChange={(e) => onCambio?.(e.target.value, e)}
          disabled={inactivo}
          aria-invalid={error ? true : undefined}
          aria-describedby={describidoPor}
          className={`block min-h-tactil w-full appearance-none rounded-lg border-2 bg-superficie py-2 pr-11 text-base text-texto disabled:cursor-not-allowed disabled:bg-superficie-alterna disabled:text-texto-suave ${
            Icono ? 'pl-11' : 'pl-3'
          } ${error ? 'border-peligro' : 'border-borde-control'}`}
        >
          <option value="" disabled>{textoPrimeraOpcion}</option>
          {!inactivo && opciones.map((o) => (
            <option key={o.valor} value={o.valor}>{o.texto}</option>
          ))}
        </select>
        <ChevronDown className="pointer-events-none absolute right-3 top-1/2 h-5 w-5 -translate-y-1/2 text-texto" aria-hidden="true" />
      </div>
      {ayuda && <p id={idAyuda} className="mt-1.5 text-sm text-texto-suave">{ayuda}</p>}
      {sinOpciones && <p className="mt-1.5 text-sm font-bold text-advertencia" role="status">{textoSinOpciones}</p>}
      {error && <p id={idError} className="mt-1.5 text-sm font-bold text-peligro">{error}</p>}
    </div>
  )
}
