import { ChevronLeft, ChevronRight } from 'lucide-react'
import ContenedorDesplazable from './ContenedorDesplazable'

export default function Pagination({ page, totalPages, totalElements, size = 10, pageLabel = 'Mostrando', onPageChange }) {
  if (!totalPages || totalPages <= 1) return null

  const desde = page * size + 1
  const hasta = Math.min((page + 1) * size, totalElements)
  const claseBase = 'inline-flex min-h-tactil min-w-tactil shrink-0 items-center justify-center gap-1 rounded-lg border-2 px-3 text-base font-bold'
  const claseNormal = 'border-borde-control bg-superficie text-texto hover:bg-superficie-alterna'
  const claseDeshabilitado = 'border-dashed border-borde-control bg-superficie-alterna text-texto-suave cursor-not-allowed'

  return (
    <div className="flex flex-col gap-3 border-t border-borde px-4 py-4 sm:px-6">
      <p className="text-base text-texto-suave">
        {pageLabel} <span className="font-bold text-texto tabular-nums">{desde}–{hasta}</span> de{' '}
        <span className="font-bold text-texto tabular-nums">{totalElements}</span>
      </p>
      <nav aria-label="Paginación">
        <ContenedorDesplazable>
          <div className="flex w-max items-center gap-2 py-1">
            <button type="button" onClick={() => onPageChange(page - 1)} disabled={page === 0}
                    className={`${claseBase} ${page === 0 ? claseDeshabilitado : claseNormal}`}>
              <ChevronLeft className="h-5 w-5" aria-hidden="true" />
              Anterior
            </button>
            {generarPaginas(page, totalPages).map((p, i) =>
              p === '...' ? (
                <span key={`e${i}`} className="px-1 text-base text-texto-suave" aria-hidden="true">…</span>
              ) : (
                <button key={p} type="button" onClick={() => onPageChange(p)}
                        aria-current={p === page ? 'page' : undefined}
                        aria-label={`Página ${p + 1}`}
                        className={`${claseBase} tabular-nums ${p === page ? 'border-primario bg-primario text-white' : claseNormal}`}>
                  {p + 1}
                </button>
              )
            )}
            <button type="button" onClick={() => onPageChange(page + 1)} disabled={page + 1 >= totalPages}
                    className={`${claseBase} ${page + 1 >= totalPages ? claseDeshabilitado : claseNormal}`}>
              Siguiente
              <ChevronRight className="h-5 w-5" aria-hidden="true" />
            </button>
          </div>
        </ContenedorDesplazable>
      </nav>
    </div>
  )
}

function generarPaginas(actual, total) {
  if (total <= 7) return Array.from({ length: total }, (_, i) => i)

  const paginas = []
  if (actual <= 2) {
    for (let i = 0; i <= 3 && i < total; i++) paginas.push(i)
    if (total > 4) { paginas.push('...'); paginas.push(total - 1) }
  } else if (actual >= total - 3) {
    paginas.push(0); paginas.push('...')
    for (let i = total - 4; i < total; i++) paginas.push(i)
  } else {
    paginas.push(0); paginas.push('...')
    for (let i = actual - 1; i <= actual + 1; i++) paginas.push(i)
    paginas.push('...'); paginas.push(total - 1)
  }
  return paginas
}
