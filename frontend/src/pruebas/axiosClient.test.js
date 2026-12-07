import { describe, it, expect, vi } from 'vitest'
import { manejarErrorRespuesta, EVENTO_AVISO } from '../api/axiosClient'

function error(status, url, mensaje) {
  return { config: { url }, response: { status, data: { mensaje } } }
}

describe('manejarErrorRespuesta', () => {
  it('cierra la sesion ante un 401 fuera del login', async () => {
    localStorage.setItem('saludoax_token', 't')
    localStorage.setItem('saludoax_user', '{}')
    await expect(manejarErrorRespuesta(error(401, '/citas/1', 'x'))).rejects.toBeDefined()
    expect(localStorage.getItem('saludoax_token')).toBeNull()
    expect(localStorage.getItem('saludoax_user')).toBeNull()
  })

  it('no cierra la sesion por un 401 del propio login', async () => {
    localStorage.setItem('saludoax_token', 't')
    await expect(manejarErrorRespuesta(error(401, '/auth/login', 'Credenciales invalidas'))).rejects.toBeDefined()
    expect(localStorage.getItem('saludoax_token')).toBe('t')
  })

  it('publica el mensaje del servidor ante 409 y 403', async () => {
    const recibido = vi.fn()
    window.addEventListener(EVENTO_AVISO, recibido)
    await expect(manejarErrorRespuesta(error(409, '/citas', 'El horario seleccionado ya esta ocupado'))).rejects.toBeDefined()
    await expect(manejarErrorRespuesta(error(403, '/pacientes/2', 'No tienes permiso para realizar esta accion'))).rejects.toBeDefined()
    window.removeEventListener(EVENTO_AVISO, recibido)
    expect(recibido).toHaveBeenCalledTimes(2)
    expect(recibido.mock.calls[0][0].detail).toEqual({ estado: 409, mensaje: 'El horario seleccionado ya esta ocupado' })
    expect(recibido.mock.calls[1][0].detail.estado).toBe(403)
  })
})
