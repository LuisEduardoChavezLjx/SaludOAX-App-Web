import { useId } from 'react'

export default function CampoTexto({
  id,
  etiqueta,
  error,
  ayuda,
  opcional = false,
  como = 'input',
  icono: Icono,
  className = '',
  claseCampo = '',
  ...props
}) {
  const idGenerado = useId()
  const idCampo = id || idGenerado
  const idError = `${idCampo}-error`
  const idAyuda = `${idCampo}-ayuda`
  const Elemento = como
  const describidoPor = [error ? idError : null, ayuda ? idAyuda : null].filter(Boolean).join(' ') || undefined

  return (
    <div className={className}>
      <label htmlFor={idCampo} className="mb-1.5 block text-base font-bold text-texto">
        {etiqueta}
        {opcional && <span className="font-normal text-texto-suave"> (opcional)</span>}
      </label>
      <div className="relative">
        {Icono && (
          <Icono className="pointer-events-none absolute left-3 top-3 h-5 w-5 text-texto-suave" aria-hidden="true" />
        )}
        <Elemento
          id={idCampo}
          aria-invalid={error ? true : undefined}
          aria-describedby={describidoPor}
          className={`block min-h-tactil w-full rounded-lg border-2 bg-superficie px-3 py-2 text-base text-texto placeholder:text-texto-suave disabled:cursor-not-allowed disabled:bg-superficie-alterna disabled:text-texto-suave ${
            Icono ? 'pl-11' : ''
          } ${error ? 'border-peligro' : 'border-borde-control'} ${claseCampo}`}
          {...props}
        />
      </div>
      {ayuda && <p id={idAyuda} className="mt-1.5 text-sm text-texto-suave">{ayuda}</p>}
      {error && <p id={idError} className="mt-1.5 text-sm font-bold text-peligro">{error}</p>}
    </div>
  )
}
