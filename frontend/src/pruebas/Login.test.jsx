import { describe, it, expect, vi, beforeEach } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'

vi.mock('../api/authService', () => ({
  login: vi.fn(),
  register: vi.fn(),
  logout: vi.fn(),
  getCurrentUser: vi.fn(() => null),
}))

import * as authService from '../api/authService'
import { AuthProvider } from '../context/AuthContext'
import Login from '../pages/Login'

function renderizar() {
  return render(
    <AuthProvider>
      <MemoryRouter initialEntries={['/login']}>
        <Login />
      </MemoryRouter>
    </AuthProvider>
  )
}

describe('formulario de inicio de sesion', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('muestra errores de campos vacios sin llamar a la API', async () => {
    renderizar()
    await userEvent.click(screen.getByRole('button', { name: 'Iniciar sesión' }))
    expect(screen.getByText('El correo es obligatorio.')).toBeInTheDocument()
    expect(screen.getByText('La contraseña es obligatoria.')).toBeInTheDocument()
    expect(authService.login).not.toHaveBeenCalled()
  })

  it('valida el formato del correo', async () => {
    renderizar()
    await userEvent.type(screen.getByLabelText('Correo electrónico'), 'sin-arroba')
    await userEvent.type(screen.getByLabelText('Contraseña'), 'Paciente123!')
    await userEvent.click(screen.getByRole('button', { name: 'Iniciar sesión' }))
    expect(screen.getByText(/Correo inválido/)).toBeInTheDocument()
    expect(authService.login).not.toHaveBeenCalled()
  })

  it('envia las credenciales con el correo recortado', async () => {
    authService.login.mockResolvedValue({ token: 't', email: 'paciente1@correo.com', rol: 'PACIENTE', nombre: 'P' })
    renderizar()
    await userEvent.type(screen.getByLabelText('Correo electrónico'), '  paciente1@correo.com ')
    await userEvent.type(screen.getByLabelText('Contraseña'), 'Paciente123!')
    await userEvent.click(screen.getByRole('button', { name: 'Iniciar sesión' }))
    expect(authService.login).toHaveBeenCalledWith('paciente1@correo.com', 'Paciente123!')
  })

  it('muestra el mensaje del servidor cuando la cuenta esta desactivada', async () => {
    authService.login.mockRejectedValue(new Error('Cuenta desactivada'))
    renderizar()
    await userEvent.type(screen.getByLabelText('Correo electrónico'), 'paciente10@correo.com')
    await userEvent.type(screen.getByLabelText('Contraseña'), 'Paciente123!')
    await userEvent.click(screen.getByRole('button', { name: 'Iniciar sesión' }))
    expect(await screen.findByRole('alert')).toHaveTextContent('Cuenta desactivada')
  })
})
