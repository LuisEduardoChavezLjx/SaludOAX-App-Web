import { describe, it, expect } from 'vitest'
import { useState } from 'react'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import CampoSeleccion, { validarSeleccion } from '../components/CampoSeleccion'

const MEDICOS = [{ valor: '1', texto: 'Dra. Ana' }, { valor: '2', texto: 'Dr. Luis' }]
const HORAS = { 1: [{ valor: '08:00', texto: '08:00' }], 2: [] }

function FormularioDependiente() {
  const [medico, setMedico] = useState('')
  const [hora, setHora] = useState('')
  const [error, setError] = useState('')
  return (
    <form onSubmit={(e) => { e.preventDefault(); setError(validarSeleccion(hora, 'Seleccione una hora')) }}>
      <CampoSeleccion id="medico" etiqueta="Médico" instruccion="Seleccione un médico" opciones={MEDICOS}
                      valor={medico} onCambio={(v) => { setMedico(v); setHora('') }} />
      <CampoSeleccion id="hora" etiqueta="Hora" instruccion="Seleccione una hora" opciones={HORAS[medico] || []}
                      valor={hora} onCambio={setHora} error={error}
                      deshabilitado={!medico} textoDeshabilitado="Primero seleccione un médico"
                      textoSinOpciones="No hay horarios disponibles para esta fecha" />
      <button type="submit">Enviar</button>
    </form>
  )
}

describe('CampoSeleccion', () => {
  it('inicia con la instruccion seleccionada, sin valor y deshabilitada para elegirse', () => {
    render(<CampoSeleccion etiqueta="Rol" instruccion="Seleccione un rol" opciones={[{ valor: 'ADMIN', texto: 'Administrador' }]} valor="" />)
    const campo = screen.getByLabelText('Rol')
    expect(campo).toHaveValue('')
    const instruccion = screen.getByRole('option', { name: 'Seleccione un rol' })
    expect(instruccion).toBeDisabled()
    expect(instruccion.selected).toBe(true)
  })

  it('la lista dependiente queda deshabilitada hasta elegir la previa', () => {
    render(<FormularioDependiente />)
    expect(screen.getByLabelText('Hora')).toBeDisabled()
    expect(screen.getByRole('option', { name: 'Primero seleccione un médico' })).toBeInTheDocument()
  })

  it('reinicia la dependiente a su instruccion cuando cambia la previa', async () => {
    render(<FormularioDependiente />)
    await userEvent.selectOptions(screen.getByLabelText('Médico'), '1')
    await userEvent.selectOptions(screen.getByLabelText('Hora'), '08:00')
    expect(screen.getByLabelText('Hora')).toHaveValue('08:00')
    await userEvent.selectOptions(screen.getByLabelText('Médico'), '2')
    expect(screen.getByLabelText('Hora')).toHaveValue('')
    expect(screen.getByRole('status')).toHaveTextContent('No hay horarios disponibles para esta fecha')
  })

  it('impide enviar con la instruccion y muestra el error junto al campo', async () => {
    render(<FormularioDependiente />)
    await userEvent.selectOptions(screen.getByLabelText('Médico'), '1')
    await userEvent.click(screen.getByRole('button', { name: 'Enviar' }))
    const hora = screen.getByLabelText('Hora')
    expect(hora).toHaveAttribute('aria-invalid', 'true')
    expect(hora).toHaveAccessibleDescription('Seleccione una hora')
  })

  it('validarSeleccion devuelve la instruccion cuando no hay valor', () => {
    expect(validarSeleccion('', 'Seleccione un médico')).toBe('Seleccione un médico')
    expect(validarSeleccion('3', 'Seleccione un médico')).toBe('')
  })
})
