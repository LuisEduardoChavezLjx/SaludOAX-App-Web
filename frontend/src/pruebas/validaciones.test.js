import { describe, it, expect } from 'vitest'
import {
  validarFormularioAcceso,
  tieneErrores,
  validarSignosVitales,
  numeroOpcional,
  RANGOS_VITALES,
} from '../utilidades/validaciones'

describe('validarFormularioAcceso', () => {
  it('exige correo y contrasena', () => {
    const errores = validarFormularioAcceso({ email: '', contrasena: '' })
    expect(errores.email).toBe('El correo es obligatorio.')
    expect(errores.contrasena).toBe('La contraseña es obligatoria.')
  })

  it('rechaza correo con formato invalido', () => {
    expect(validarFormularioAcceso({ email: 'correo-sin-arroba', contrasena: 'Clave123!' }).email)
      .toMatch(/Correo inválido/)
  })

  it('rechaza contrasena debil', () => {
    expect(validarFormularioAcceso({ email: 'a@b.com', contrasena: 'clave123' }).contrasena)
      .toMatch(/mínimo 8 caracteres/)
  })

  it('acepta datos validos', () => {
    const errores = validarFormularioAcceso({ email: ' paciente1@correo.com ', contrasena: 'Paciente123!' })
    expect(tieneErrores(errores)).toBe(false)
  })
})

describe('validarSignosVitales', () => {
  it('acepta campos vacios porque son opcionales', () => {
    expect(validarSignosVitales({ pesoKg: '', presionSistolica: '', presionDiastolica: '', contextoSalud: '' })).toEqual({})
  })

  it('acepta valores dentro de rango', () => {
    expect(validarSignosVitales({ pesoKg: '70.5', presionSistolica: '120', presionDiastolica: '80' })).toEqual({})
  })

  it.each([
    ['pesoKg', '0'],
    ['pesoKg', '401'],
    ['presionSistolica', '49'],
    ['presionSistolica', '301'],
    ['presionDiastolica', '29'],
    ['presionDiastolica', '201'],
    ['pesoKg', 'abc'],
  ])('rechaza %s = %s', (campo, valor) => {
    const errores = validarSignosVitales({ [campo]: valor })
    expect(errores[campo]).toBe(RANGOS_VITALES[campo].mensaje)
  })

  it('exige diastolica menor que sistolica', () => {
    expect(validarSignosVitales({ presionSistolica: '90', presionDiastolica: '95' }).presionDiastolica)
      .toMatch(/menor que la sistólica/)
  })

  it('limita el motivo a 500 caracteres', () => {
    expect(validarSignosVitales({ contextoSalud: 'x'.repeat(501) }).contextoSalud).toBeDefined()
    expect(validarSignosVitales({ contextoSalud: 'x'.repeat(500) }).contextoSalud).toBeUndefined()
  })
})

describe('numeroOpcional', () => {
  it('convierte vacio en null y texto numerico en numero', () => {
    expect(numeroOpcional('')).toBeNull()
    expect(numeroOpcional('  ')).toBeNull()
    expect(numeroOpcional(undefined)).toBeNull()
    expect(numeroOpcional('72.5')).toBe(72.5)
  })
})
