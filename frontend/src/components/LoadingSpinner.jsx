import { Loader2 } from 'lucide-react'

export default function LoadingSpinner({ texto = 'Cargando…' }) {
  return (
    <div className="flex flex-col items-center justify-center py-16 text-texto-suave" role="status">
      <Loader2 className="h-10 w-10 animate-spin" aria-hidden="true" />
      <p className="mt-4 text-base">{texto}</p>
    </div>
  )
}
