import { describe, it, expect } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import InsigniaTriaje from '../components/InsigniaTriaje'
import LeyendaTriaje from '../components/LeyendaTriaje'
import { NIVELES_TRIAJE } from '../utilidades/triaje'

describe('InsigniaTriaje', () => {
  it.each([
    ['ROJO', 1, 'Inmediata', 'bg-triaje-rojo'],
    ['NARANJA', 2, 'Muy urgente', 'bg-triaje-naranja'],
    ['AMARILLO', 3, 'Urgente', 'bg-triaje-amarillo'],
    ['VERDE', 4, 'Poco urgente', 'bg-triaje-verde'],
    ['AZUL', 5, 'No urgente', 'bg-triaje-azul'],
  ])('%s muestra numero, nombre e icono en insignia rectangular', (clave, numero, nombre, clase) => {
    const { container } = render(<InsigniaTriaje gravedad={clave} />)
    const insignia = container.firstChild
    expect(insignia).toHaveAttribute('data-nivel', String(numero))
    expect(insignia).toHaveTextContent(`Nivel de triaje ${numero}${nombre}`)
    expect(insignia.className).toContain('rounded-md')
    expect(insignia.className).not.toContain('rounded-full')
    expect(insignia.className).toContain(clase)
    expect(insignia.querySelector('svg')).not.toBeNull()
  })

  it('muestra la etiqueta completa cuando se pide', () => {
    render(<InsigniaTriaje gravedad="ROJO" completa />)
    expect(screen.getByText('Inmediata (valorar traslado a urgencias)')).toBeInTheDocument()
  })

  it('indica cuando aun no hay estimacion', () => {
    render(<InsigniaTriaje gravedad={null} />)
    expect(screen.getByText('Sin estimar')).toBeInTheDocument()
  })

  it('define cinco niveles ordenados de mas a menos grave', () => {
    expect(NIVELES_TRIAJE.map((n) => n.clave)).toEqual(['ROJO', 'NARANJA', 'AMARILLO', 'VERDE', 'AZUL'])
    expect(NIVELES_TRIAJE.map((n) => n.duracionMin)).toEqual([40, 40, 25, 15, 10])
  })
})

describe('LeyendaTriaje', () => {
  it('despliega las cinco etiquetas en lenguaje sencillo', async () => {
    render(<LeyendaTriaje />)
    await userEvent.click(screen.getByText('¿Qué significan los colores?'))
    for (const n of NIVELES_TRIAJE) {
      expect(screen.getByText(n.etiqueta)).toBeVisible()
      expect(screen.getByText(n.descripcion)).toBeVisible()
    }
  })
})
