import { LogoMarca } from './LogoMarca'
import ControlTamanoLetra from './ControlTamanoLetra'

export default function PantallaAcceso({ titulo, descripcion, children }) {
  return (
    <div className="flex min-h-screen flex-col bg-fondo text-texto">
      <header className="border-b-4 border-dorado bg-superficie">
        <div className="mx-auto flex max-w-5xl flex-wrap items-center justify-between gap-3 px-4 py-3">
          <div className="flex items-center gap-3">
            <LogoMarca />
            <span>
              <span className="block text-lg font-bold leading-tight text-acento">SaludOAX</span>
              <span className="block text-sm text-texto-suave">IMSS Bienestar</span>
            </span>
          </div>
          <ControlTamanoLetra />
        </div>
      </header>
      <main className="flex flex-1 items-start justify-center px-4 py-6 sm:items-center sm:py-10">
        <div className="w-full max-w-md rounded-2xl border border-borde bg-superficie p-5 shadow-sm sm:p-8">
          <h1 className="text-3xl font-bold text-acento">{titulo}</h1>
          {descripcion && <p className="mt-2 text-base text-texto-suave">{descripcion}</p>}
          <div className="mt-6">{children}</div>
        </div>
      </main>
    </div>
  )
}
