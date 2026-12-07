import { describe, it, expect, vi } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'
import { Save, Trash2, Pencil, CalendarClock, LogOut } from 'lucide-react'
import Boton from '../components/Boton'
import DialogoConfirmacion from '../components/DialogoConfirmacion'

describe('Boton', () => {
  it.each([
    ['primario', Save, 'Guardar', 'bg-primario'],
    ['secundario', Pencil, 'Editar', 'border-primario'],
    ['peligro', Trash2, 'Eliminar', 'bg-peligro'],
    ['advertencia', CalendarClock, 'Reprogramar', 'bg-advertencia'],
    ['neutro', LogOut, 'Cerrar sesión', 'border-borde-control'],
  ])('variante %s muestra icono y texto visible', (variante, Icono, texto, clase) => {
    render(<Boton variante={variante} icono={Icono}>{texto}</Boton>)
    const boton = screen.getByRole('button', { name: texto })
    expect(boton).toHaveAttribute('data-variante', variante)
    expect(boton.className).toContain(clase)
    expect(boton.querySelector('svg')).not.toBeNull()
    expect(boton).toHaveTextContent(texto)
  })

  it('en carga muestra el texto de progreso, el icono giratorio y se deshabilita', () => {
    render(<Boton icono={Save} cargando textoCargando="Guardando…">Guardar</Boton>)
    const boton = screen.getByRole('button', { name: 'Guardando…' })
    expect(boton).toBeDisabled()
    expect(boton).toHaveAttribute('aria-busy', 'true')
    expect(boton.querySelector('svg.animate-spin')).not.toBeNull()
  })

  it('deshabilitado se ve distinto y explica el motivo', () => {
    render(<Boton icono={Save} disabled motivoDeshabilitado="Primero seleccione una hora">Guardar</Boton>)
    const boton = screen.getByRole('button', { name: 'Guardar' })
    expect(boton).toBeDisabled()
    expect(boton.className).toContain('border-dashed')
    expect(boton).toHaveAccessibleDescription('Primero seleccione una hora')
  })

  it('puede funcionar como enlace', () => {
    render(<MemoryRouter><Boton to="/agendar-cita" icono={Save}>Agendar cita</Boton></MemoryRouter>)
    expect(screen.getByRole('link', { name: 'Agendar cita' })).toHaveAttribute('href', '/agendar-cita')
  })
})

describe('DialogoConfirmacion', () => {
  function renderizar(props = {}) {
    const onConfirmar = vi.fn()
    const onCancelar = vi.fn()
    render(
      <DialogoConfirmacion
        abierto
        titulo="Cancelar cita"
        mensaje="¿Desea cancelar la cita del 12 de diciembre a las 10:30?"
        textoConfirmar="Sí, cancelar cita"
        iconoConfirmar={Trash2}
        onConfirmar={onConfirmar}
        onCancelar={onCancelar}
        {...props}
      />
    )
    return { onConfirmar, onCancelar }
  }

  it('es un alertdialog con mensaje claro y foco inicial en conservar', () => {
    renderizar()
    const dialogo = screen.getByRole('alertdialog', { name: 'Cancelar cita' })
    expect(dialogo).toHaveAccessibleDescription('¿Desea cancelar la cita del 12 de diciembre a las 10:30?')
    expect(screen.getByRole('button', { name: 'No, conservar' })).toHaveFocus()
    expect(screen.getByRole('button', { name: 'Sí, cancelar cita' })).toHaveAttribute('data-variante', 'peligro')
  })

  it('atrapa el foco dentro del dialogo', async () => {
    renderizar()
    const conservar = screen.getByRole('button', { name: 'No, conservar' })
    const cerrar = screen.getByRole('button', { name: 'Cerrar' })
    await userEvent.tab()
    expect(screen.getByRole('button', { name: 'Sí, cancelar cita' })).toHaveFocus()
    await userEvent.tab()
    expect(cerrar).toHaveFocus()
    await userEvent.tab({ shift: true })
    expect(screen.getByRole('button', { name: 'Sí, cancelar cita' })).toHaveFocus()
    conservar.focus()
    expect(conservar).toHaveFocus()
  })

  it('confirma, cancela y cierra con Escape', async () => {
    const { onConfirmar, onCancelar } = renderizar()
    await userEvent.click(screen.getByRole('button', { name: 'Sí, cancelar cita' }))
    expect(onConfirmar).toHaveBeenCalledTimes(1)
    await userEvent.click(screen.getByRole('button', { name: 'No, conservar' }))
    expect(onCancelar).toHaveBeenCalledTimes(1)
    await userEvent.keyboard('{Escape}')
    expect(onCancelar).toHaveBeenCalledTimes(2)
  })
})
