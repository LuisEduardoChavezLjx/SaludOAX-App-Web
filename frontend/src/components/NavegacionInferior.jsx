import { NavLink } from 'react-router-dom'
import { NAVEGACION_POR_ROL } from './navegacion'

export default function NavegacionInferior({ rol }) {
  const elementos = NAVEGACION_POR_ROL[rol] || []
  if (elementos.length === 0) return null
  return (
    <nav aria-label="Menú principal"
         className="fixed inset-x-0 bottom-0 z-40 border-t-2 border-primario bg-superficie pb-[env(safe-area-inset-bottom)] lg:hidden">
      <ul className="grid" style={{ gridTemplateColumns: `repeat(${elementos.length}, minmax(0, 1fr))` }}>
        {elementos.map((e) => (
          <li key={e.to}>
            <NavLink
              to={e.to}
              end
              className={({ isActive }) =>
                `flex min-h-16 flex-col items-center justify-center gap-0.5 px-1 py-1.5 text-center text-xs font-bold leading-tight ${
                  isActive ? 'bg-primario text-white' : 'text-primario hover:bg-primario-suave'
                }`
              }
            >
              <e.icono className="h-6 w-6 shrink-0" aria-hidden="true" />
              <span>{e.corta}</span>
            </NavLink>
          </li>
        ))}
      </ul>
    </nav>
  )
}
