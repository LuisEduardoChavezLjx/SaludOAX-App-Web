import { describe, it, expect } from 'vitest'
import { fechaLocalISO, formatoFechaLarga } from '../utilidades/fechas'

describe('fechaLocalISO', () => {
  it('usa la fecha local con ceros a la izquierda', () => {
    expect(fechaLocalISO(new Date(2026, 0, 5, 23, 59))).toBe('2026-01-05')
  })

  it('no se recorre al dia siguiente por zona horaria a medianoche local', () => {
    expect(fechaLocalISO(new Date(2026, 11, 31, 23, 30))).toBe('2026-12-31')
  })
})

describe('formatoFechaLarga', () => {
  it('formatea en espanol de Mexico sin desfase de zona horaria', () => {
    const texto = formatoFechaLarga('2026-07-05')
    expect(texto).toMatch(/5/)
    expect(texto.toLowerCase()).toMatch(/julio/)
    expect(texto).toMatch(/2026/)
  })
})
