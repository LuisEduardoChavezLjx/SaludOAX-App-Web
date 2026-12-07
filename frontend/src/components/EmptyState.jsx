import { CircleCheck } from 'lucide-react'

export default function EmptyState({ icon: Icono = CircleCheck, title, description, children }) {
  return (
    <div className="rounded-2xl border border-borde bg-superficie px-4 py-10 sm:px-6">
      <div className="mx-auto max-w-[46ch] text-center">
        <span className="inline-flex h-14 w-14 items-center justify-center rounded-full bg-superficie-alterna text-texto-suave">
          <Icono className="h-7 w-7" aria-hidden="true" />
        </span>
        <h2 className="mt-4 text-xl font-bold">{title}</h2>
        {description && <p className="mt-2 text-base text-texto-suave">{description}</p>}
        {children && <div className="mt-5 flex flex-col items-center gap-3">{children}</div>}
      </div>
    </div>
  )
}
