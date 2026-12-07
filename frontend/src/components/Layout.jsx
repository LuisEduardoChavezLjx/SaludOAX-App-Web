import Sidebar from './Sidebar'
import Header from './Header'
import NavegacionInferior from './NavegacionInferior'
import { useAuth } from '../context/AuthContext'

export default function Layout({ title, subtitle, accion, children }) {
  const { user } = useAuth()

  return (
    <div className="flex min-h-screen flex-col bg-fondo text-texto">
      <a href="#contenido-principal"
         className="sr-only z-50 rounded-lg bg-primario px-4 py-3 font-bold text-white focus:not-sr-only focus:fixed focus:left-3 focus:top-3">
        Saltar al contenido
      </a>
      <Header />
      <div className="flex flex-1">
        <Sidebar rol={user?.rol} />
        <main id="contenido-principal" tabIndex={-1} className="min-w-0 flex-1 px-4 pb-28 pt-5 sm:px-6 lg:px-8 lg:pb-10">
          <div className="mx-auto max-w-6xl">
            <div className="mb-6 flex flex-col gap-4 md:flex-row md:items-end md:justify-between">
              <div className="min-w-0">
                <h1 className="text-3xl font-bold text-acento">{title}</h1>
                {subtitle && <p className="mt-1 text-lg text-texto-suave first-letter:uppercase">{subtitle}</p>}
              </div>
              {accion && <div className="shrink-0">{accion}</div>}
            </div>
            {children}
          </div>
        </main>
      </div>
      <NavegacionInferior rol={user?.rol} />
    </div>
  )
}
