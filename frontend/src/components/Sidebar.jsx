import { NavLink } from 'react-router-dom'
import { NAVEGACION_POR_ROL, ETIQUETAS_ROL } from './navegacion'

export default function Sidebar({ rol }) {
  const elementos = NAVEGACION_POR_ROL[rol] || []
  return (
    <aside className="hidden w-72 shrink-0 flex-col bg-primario-oscuro text-white lg:flex" aria-label="Menú principal">
      <nav className="sticky top-0 flex flex-1 flex-col gap-1 p-4">
        <p className="px-3 pb-2 pt-2 text-sm font-bold text-white">{ETIQUETAS_ROL[rol]}</p>
        {elementos.map((e) => (
          <NavLink
            key={e.to}
            to={e.to}
            end
            className={({ isActive }) =>
              `flex min-h-tactil items-center gap-3 rounded-lg px-3 py-2 text-base font-bold ${
                isActive ? 'bg-white text-primario-oscuro' : 'text-white hover:bg-white/15'
              }`
            }
          >
            <e.icono className="h-6 w-6 shrink-0" aria-hidden="true" />
            {e.etiqueta}
          </NavLink>
        ))}
      </nav>
      <p className="border-t border-white/30 px-7 py-4 text-sm text-white">Unidad Médica Rural · IMSS Bienestar</p>
    </aside>
  )
}
