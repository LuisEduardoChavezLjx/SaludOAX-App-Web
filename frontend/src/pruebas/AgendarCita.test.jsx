import { describe, it, expect, vi, beforeEach } from 'vitest'
import { render, screen, fireEvent, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'

vi.mock('../api/authService', () => ({
  login: vi.fn(),
  register: vi.fn(),
  logout: vi.fn(),
  getCurrentUser: vi.fn(() => ({ email: 'paciente1@correo.com', rol: 'PACIENTE', nombre: 'Paciente' })),
}))
vi.mock('../api/medicoService', () => ({
  listarMedicos: vi.fn(),
  obtenerDisponibilidad: vi.fn(),
  obtenerMiPerfil: vi.fn(),
}))
vi.mock('../api/pacienteService', () => ({
  obtenerMiPerfil: vi.fn(),
}))
vi.mock('../api/citaService', () => ({
  crearCita: vi.fn(),
}))

import { listarMedicos, obtenerDisponibilidad } from '../api/medicoService'
import { obtenerMiPerfil } from '../api/pacienteService'
import { crearCita } from '../api/citaService'
import { AuthProvider } from '../context/AuthContext'
import AgendarCita from '../pages/AgendarCita'

const FECHA = '2030-01-07'

function renderizar() {
  return render(
    <AuthProvider>
      <MemoryRouter>
        <AgendarCita />
      </MemoryRouter>
    </AuthProvider>
  )
}

async function elegirMedicoYFecha() {
  renderizar()
  const selectorMedico = await screen.findByLabelText('Médico')
  await waitFor(() => expect(screen.getByRole('option', { name: /Dra. Ana/ })).toBeInTheDocument())
  await userEvent.selectOptions(selectorMedico, '1')
  fireEvent.change(screen.getByLabelText('Fecha'), { target: { value: FECHA } })
  await waitFor(() => expect(obtenerDisponibilidad).toHaveBeenCalledWith('1', FECHA))
  await screen.findByRole('option', { name: '08:00' })
}

describe('AgendarCita', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    listarMedicos.mockResolvedValue({
      contenido: [
        { id: 1, nombre: 'Dra. Ana', especialidad: 'Cardiologia', disponible: true },
        { id: 2, nombre: 'Dr. Inactivo', especialidad: 'Pediatria', disponible: false },
      ],
    })
    obtenerMiPerfil.mockResolvedValue({ id: 1 })
    obtenerDisponibilidad.mockResolvedValue([
      { hora: '08:00', disponible: true },
      { hora: '08:30', disponible: false },
      { hora: '09:00', disponible: true },
    ])
  })

  it('carga hasta 200 medicos y oculta los no disponibles', async () => {
    renderizar()
    await screen.findByRole('option', { name: /Dra. Ana/ })
    expect(listarMedicos).toHaveBeenCalledWith(0, 200)
    expect(screen.queryByRole('option', { name: /Dr. Inactivo/ })).not.toBeInTheDocument()
  })

  it('ofrece solo las franjas libres que devuelve la disponibilidad', async () => {
    await elegirMedicoYFecha()
    expect(screen.getByRole('option', { name: '08:00' })).toBeInTheDocument()
    expect(screen.getByRole('option', { name: '09:00' })).toBeInTheDocument()
    expect(screen.queryByRole('option', { name: '08:30' })).not.toBeInTheDocument()
  })

  it('valida rangos de signos vitales antes de enviar', async () => {
    await elegirMedicoYFecha()
    await userEvent.selectOptions(screen.getByLabelText('Hora'), '09:00')
    await userEvent.type(screen.getByLabelText(/Presión sistólica/), '400')
    await userEvent.click(screen.getByRole('button', { name: 'Agendar cita' }))
    expect(screen.getByText(/sistólica debe estar entre 50 y 300/)).toBeInTheDocument()
    expect(crearCita).not.toHaveBeenCalled()
  })

  it('envia la cita con signos vitales y motivo', async () => {
    crearCita.mockResolvedValue({ id: 99, estado: 'PENDIENTE' })
    await elegirMedicoYFecha()
    await userEvent.selectOptions(screen.getByLabelText('Hora'), '09:00')
    await userEvent.type(screen.getByLabelText(/Peso/), '70.5')
    await userEvent.type(screen.getByLabelText(/Presión sistólica/), '130')
    await userEvent.type(screen.getByLabelText(/Presión diastólica/), '85')
    await userEvent.type(screen.getByLabelText(/Motivo de consulta/), 'Dolor de cabeza')
    await userEvent.click(screen.getByRole('button', { name: 'Agendar cita' }))
    await waitFor(() => expect(crearCita).toHaveBeenCalledWith({
      medicoId: 1,
      fechaHora: '2030-01-07T09:00:00',
      pesoKg: 70.5,
      presionSistolica: 130,
      presionDiastolica: 85,
      contextoSalud: 'Dolor de cabeza',
    }))
    expect(await screen.findByText('Cita agendada correctamente.')).toBeInTheDocument()
  })

  it('muestra el conflicto del servidor si otro paciente tomo el horario', async () => {
    crearCita.mockRejectedValue({ response: { status: 409, data: { mensaje: 'El horario seleccionado ya esta ocupado' } } })
    await elegirMedicoYFecha()
    await userEvent.selectOptions(screen.getByLabelText('Hora'), '08:00')
    await userEvent.click(screen.getByRole('button', { name: 'Agendar cita' }))
    expect(await screen.findByText('El horario seleccionado ya esta ocupado')).toBeInTheDocument()
  })
})
