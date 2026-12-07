import { describe, it, expect, vi } from 'vitest'
import { render, screen, fireEvent, act } from '@testing-library/react'
import ContenedorDesplazable from '../components/ContenedorDesplazable'

function simularMedidas(el, { scrollWidth, clientWidth, scrollLeft }) {
  Object.defineProperty(el, 'scrollWidth', { configurable: true, value: scrollWidth })
  Object.defineProperty(el, 'clientWidth', { configurable: true, value: clientWidth })
  Object.defineProperty(el, 'scrollLeft', { configurable: true, writable: true, value: scrollLeft })
}

function renderizar() {
  render(
    <ContenedorDesplazable etiqueta="Días disponibles">
      <div style={{ width: 2000 }}>contenido ancho</div>
    </ContenedorDesplazable>
  )
  return screen.getByTestId('area-desplazable')
}

describe('ContenedorDesplazable', () => {
  it('no muestra flechas ni sombras cuando el contenido cabe', () => {
    const area = renderizar()
    simularMedidas(area, { scrollWidth: 300, clientWidth: 300, scrollLeft: 0 })
    act(() => { fireEvent.scroll(area) })
    expect(screen.queryByRole('button', { name: 'Ver anterior' })).not.toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Ver siguiente' })).not.toBeInTheDocument()
    expect(screen.queryByTestId('sombra-izquierda')).not.toBeInTheDocument()
    expect(screen.queryByTestId('sombra-derecha')).not.toBeInTheDocument()
  })

  it('al inicio solo ofrece avanzar con sombra derecha', () => {
    const area = renderizar()
    simularMedidas(area, { scrollWidth: 1000, clientWidth: 300, scrollLeft: 0 })
    act(() => { fireEvent.scroll(area) })
    expect(screen.getByRole('button', { name: 'Ver siguiente' })).toBeInTheDocument()
    expect(screen.getByTestId('sombra-derecha')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Ver anterior' })).not.toBeInTheDocument()
  })

  it('en medio muestra ambas flechas y al final solo retroceder', () => {
    const area = renderizar()
    simularMedidas(area, { scrollWidth: 1000, clientWidth: 300, scrollLeft: 300 })
    act(() => { fireEvent.scroll(area) })
    expect(screen.getByRole('button', { name: 'Ver anterior' })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Ver siguiente' })).toBeInTheDocument()

    simularMedidas(area, { scrollWidth: 1000, clientWidth: 300, scrollLeft: 700 })
    act(() => { fireEvent.scroll(area) })
    expect(screen.getByRole('button', { name: 'Ver anterior' })).toBeInTheDocument()
    expect(screen.getByTestId('sombra-izquierda')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Ver siguiente' })).not.toBeInTheDocument()
  })

  it('cada clic desplaza aproximadamente el 80 por ciento del ancho visible', () => {
    const area = renderizar()
    simularMedidas(area, { scrollWidth: 1000, clientWidth: 300, scrollLeft: 0 })
    area.scrollBy = vi.fn()
    act(() => { fireEvent.scroll(area) })
    fireEvent.click(screen.getByRole('button', { name: 'Ver siguiente' }))
    expect(area.scrollBy).toHaveBeenCalledWith(expect.objectContaining({ left: 240 }))
  })

  it('las flechas son botones enfocables', () => {
    const area = renderizar()
    simularMedidas(area, { scrollWidth: 1000, clientWidth: 300, scrollLeft: 0 })
    act(() => { fireEvent.scroll(area) })
    const siguiente = screen.getByRole('button', { name: 'Ver siguiente' })
    siguiente.focus()
    expect(siguiente).toHaveFocus()
  })
})
