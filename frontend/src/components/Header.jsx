import { useNavigate } from 'react-router-dom'
import { LogOut } from 'lucide-react'
import { useAuth } from '../context/AuthContext'
import { LogoMarca } from './LogoMarca'
import Boton from './Boton'
import ControlTamanoLetra from './ControlTamanoLetra'

export default function Header() {
  const { user, logout } = useAuth()
  const navigate = useNavigate()

  const cerrarSesion = async () => {
    await logout()
    navigate('/login')
  }

  return (
    <header className="border-b-4 border-dorado bg-superficie">
      <div className="flex flex-wrap items-center justify-between gap-3 px-4 py-3 sm:px-6">
        <div className="flex min-w-0 items-center gap-3">
          <LogoMarca />
          <span className="min-w-0">
            <span className="block text-lg font-bold leading-tight text-acento">SaludOAX</span>
            <span className="hidden text-sm text-texto-suave sm:block">IMSS Bienestar</span>
          </span>
        </div>
        <div className="flex flex-wrap items-center justify-end gap-3">
          <ControlTamanoLetra className="hidden md:flex" />
          {user && (
            <span className="hidden max-w-[16rem] truncate text-base font-bold xl:block">{user.nombre || user.email}</span>
          )}
          {user && <Boton variante="neutro" icono={LogOut} onClick={cerrarSesion}>Cerrar sesión</Boton>}
        </div>
      </div>
      <div className="border-t border-superficie-alterna px-4 py-2 md:hidden">
        <ControlTamanoLetra />
      </div>
    </header>
  )
}
