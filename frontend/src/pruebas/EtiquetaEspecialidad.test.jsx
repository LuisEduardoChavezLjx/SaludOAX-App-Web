import { describe, it, expect } from 'vitest'
import { render, screen } from '@testing-library/react'
import EtiquetaEspecialidad from '../components/EtiquetaEspecialidad'
import { estiloEspecialidad, normalizarNombre } from '../utilidades/especialidades'
import { TODAS_LAS_PALETAS_ESPECIALIDAD } from '../utilidades/paletaEspecialidades'

const COLORES_TRIAJE = ['#B71C1C', '#F57C00', '#FDD835', '#1B5E20', '#0D47A1']

describe('especialidades', () => {
  it('normaliza el nombre sin acentos ni mayusculas', () => {
    expect(normalizarNombre('  Pediatría ')).toBe('pediatria')
    expect(normalizarNombre('Ginecología  y Obstetricia')).toBe('ginecologia y obstetricia')
  })

  it('asigna el mismo color a la misma especialidad sin importar acentos', () => {
    expect(estiloEspecialidad('Pediatría')).toEqual(estiloEspecialidad('pediatria'))
    expect(estiloEspecialidad('Medicina General').respaldo).toBe(false)
  })

  it('usa un color de respaldo determinista para especialidades no mapeadas', () => {
    const primera = estiloEspecialidad('Cardiologia')
    const segunda = estiloEspecialidad('Cardiología')
    expect(primera.respaldo).toBe(true)
    expect(primera).toEqual(segunda)
    expect(estiloEspecialidad('Dermatologia').respaldo).toBe(true)
  })

  it('no reutiliza ningun color de triaje', () => {
    for (const p of TODAS_LAS_PALETAS_ESPECIALIDAD) {
      expect(COLORES_TRIAJE).not.toContain(p.fondo.toUpperCase())
      expect(COLORES_TRIAJE).not.toContain(p.texto.toUpperCase())
    }
  })
})

describe('EtiquetaEspecialidad', () => {
  it('muestra una pildora redondeada con icono y nombre', () => {
    render(<EtiquetaEspecialidad nombre="Odontología" />)
    const etiqueta = screen.getByText('Odontología').parentElement
    expect(etiqueta.className).toContain('rounded-full')
    expect(etiqueta.querySelector('svg')).not.toBeNull()
    expect(etiqueta).toHaveStyle({ backgroundColor: '#CCF2EF', color: '#115E59' })
  })

  it('marca las especialidades de respaldo', () => {
    render(<EtiquetaEspecialidad nombre="Traumatologia" />)
    expect(screen.getByText('Traumatologia').parentElement).toHaveAttribute('data-respaldo', 'true')
  })
})
