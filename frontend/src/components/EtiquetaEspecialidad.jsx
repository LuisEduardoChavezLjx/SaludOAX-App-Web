import { estiloEspecialidad } from '../utilidades/especialidades'

export default function EtiquetaEspecialidad({ nombre, className = '' }) {
  if (!nombre) return null
  const estilo = estiloEspecialidad(nombre)
  const Icono = estilo.icono
  return (
    <span
      className={`inline-flex max-w-full items-center gap-1.5 rounded-full border-2 px-3 py-1 text-sm font-bold ${className}`}
      style={{ backgroundColor: estilo.fondo, color: estilo.texto, borderColor: estilo.texto }}
      data-respaldo={estilo.respaldo || undefined}
    >
      <Icono className="h-4 w-4 shrink-0" aria-hidden="true" />
      <span className="truncate">{nombre}</span>
    </span>
  )
}
