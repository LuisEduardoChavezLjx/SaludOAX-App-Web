import { useAuth } from '../context/AuthContext'
import { useNavigate } from 'react-router-dom'
import { LogOut } from 'lucide-react'
import ControlTamanoLetra from './ControlTamanoLetra'

function getInitials(name) {
  if (!name) return '??'
  const parts = name.split(' ')
  if (parts.length >= 2) return (parts[0][0] + parts[1][0]).toUpperCase()
  return name.slice(0, 2).toUpperCase()
}

export default function Header({ title, subtitle, accion, onAbrirMenu }) {
  const { user, logout } = useAuth()
  const navigate = useNavigate()

  const handleLogout = async () => {
    await logout()
    navigate('/login')
  }

  const hoy = new Date().toLocaleDateString('es-MX', {
    weekday: 'long',
    day: 'numeric',
    month: 'long',
    year: 'numeric',
  })

  const nombre = user?.nombre || user?.email || ''
  const email = user?.email || ''
  const iniciales = getInitials(nombre)

  return (
      <header className="h-16 shrink-0 bg-white border-b border-line flex items-center justify-between gap-3 px-4 sm:px-6 lg:px-8">
        <div className="flex items-center gap-3 sm:gap-4 min-w-0">
          <button
              type="button"
              onClick={onAbrirMenu}
              className="lg:hidden rounded-lg border border-line p-2 text-muted hover:bg-subtle hover:text-ink"
              aria-label="Abrir menú"
              aria-controls="menu-lateral"
          >
            <svg xmlns="http://www.w3.org/2000/svg" fill="none" viewBox="0 0 24 24" strokeWidth="2" stroke="currentColor" className="w-5 h-5">
              <path strokeLinecap="round" strokeLinejoin="round" d="M3.75 6.75h16.5M3.75 12h16.5m-16.5 5.25h16.5" />
            </svg>
          </button>
          <h1 className="text-lg font-semibold tracking-[-0.01em] truncate">{title}</h1>
          {subtitle && <span className="text-sm text-muted hidden md:inline truncate">{subtitle}</span>}
          {!subtitle && <span className="text-sm text-muted hidden md:inline capitalize">{hoy}</span>}
          {accion && <div className="shrink-0">{accion}</div>}
        </div>

        <div className="flex items-center gap-4 shrink-0">
          <ControlTamanoLetra className="hidden md:flex" />
          <div className="flex items-center gap-3">
          <span className="w-9 h-9 rounded-full bg-brand-700 text-white text-xs font-semibold flex items-center justify-center">
            {iniciales}
          </span>
            <span className="leading-tight hidden md:block">
            <span className="block text-sm font-semibold truncate max-w-[180px]">{nombre}</span>
            <span className="block text-xs text-muted truncate max-w-[180px]">{email}</span>
          </span>
          </div>
          <button
              onClick={handleLogout}
              className="flex items-center gap-2 rounded-lg border border-line px-3 py-2 text-sm font-semibold text-muted hover:bg-subtle hover:text-ink transition-colors duration-150"
          >
            <LogOut className="w-5 h-5" />
            <span className="hidden sm:inline">Cerrar sesión</span>
          </button>
        </div>
      </header>
  )
}
