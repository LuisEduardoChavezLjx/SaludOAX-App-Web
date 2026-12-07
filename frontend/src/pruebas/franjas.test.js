import { describe, it, expect } from 'vitest'
import { franjasLibres, construirFechaHora, etiquetaOrigen, mensajeSinHorarios } from '../utilidades/franjas'

const franjas = [
  { hora: '08:00', disponible: true },
  { hora: '08:30', disponible: false },
  { hora: '10:00:00', disponible: true },
  { hora: '10:30', disponible: true },
]

describe('franjasLibres', () => {
  it('ofrece solo las franjas disponibles en una fecha futura', () => {
    expect(franjasLibres(franjas, '2030-01-07', new Date(2029, 0, 1, 12, 0))).toEqual(['08:00', '10:00', '10:30'])
  })

  it('descarta las franjas que ya pasaron cuando la fecha es hoy', () => {
    const ahora = new Date(2030, 0, 7, 9, 45)
    expect(franjasLibres(franjas, '2030-01-07', ahora)).toEqual(['10:00', '10:30'])
  })

  it('exige al menos 15 minutos de anticipacion el mismo dia', () => {
    const tarde = [
      { hora: '16:30', disponible: true },
      { hora: '16:35', disponible: true },
      { hora: '16:40', disponible: true },
      { hora: '17:00', disponible: true },
    ]
    expect(franjasLibres(tarde, '2030-01-07', new Date(2030, 0, 7, 16, 25))).toEqual(['16:40', '17:00'])
    expect(franjasLibres(tarde, '2030-01-07', new Date(2030, 0, 7, 16, 25, 30))).toEqual(['17:00'])
  })

  it('explica cuando ya no quedan horarios hoy', () => {
    const ahora = new Date(2030, 0, 7, 19, 0)
    expect(mensajeSinHorarios('2030-01-07', ahora)).toBe('Ya no hay horarios disponibles para hoy. Seleccione otra fecha.')
    expect(mensajeSinHorarios('2030-01-08', ahora)).toBe('No hay horarios disponibles para esta fecha')
  })

  it('devuelve lista vacia si no hay franjas', () => {
    expect(franjasLibres(undefined, '2030-01-07')).toEqual([])
  })
})

describe('construirFechaHora', () => {
  it('arma la fecha y hora local que espera la API', () => {
    expect(construirFechaHora('2030-01-07', '09:30')).toBe('2030-01-07T09:30:00')
    expect(construirFechaHora('2030-01-07', '09:30:00')).toBe('2030-01-07T09:30:00')
  })
})

describe('etiquetaOrigen', () => {
  it('describe el origen de la estimacion', () => {
    expect(etiquetaOrigen(null)).toBeNull()
    expect(etiquetaOrigen({ origen: 'IA', confirmada: false })).toBe('IA')
    expect(etiquetaOrigen({ origen: 'RESPALDO', confirmada: false })).toBe('Respaldo')
    expect(etiquetaOrigen({ origen: 'IA', confirmada: true })).toBe('Confirmada por el médico')
  })
})
