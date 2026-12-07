export const CLAVE_TAMANO_LETRA = 'saludoax_tamano_letra'

export const TAMANOS_LETRA = [
  { clave: 'A', escala: 1, etiqueta: 'normal' },
  { clave: 'A+', escala: 1.15, etiqueta: 'grande' },
  { clave: 'A++', escala: 1.3, etiqueta: 'muy grande' },
]

export function leerTamanoLetra() {
  try {
    const guardado = localStorage.getItem(CLAVE_TAMANO_LETRA)
    return TAMANOS_LETRA.some((t) => t.clave === guardado) ? guardado : 'A'
  } catch {
    return 'A'
  }
}

export function aplicarTamanoLetra(clave) {
  const tamano = TAMANOS_LETRA.find((t) => t.clave === clave) || TAMANOS_LETRA[0]
  document.documentElement.style.setProperty('--escala-letra', String(tamano.escala))
  try {
    localStorage.setItem(CLAVE_TAMANO_LETRA, tamano.clave)
  } catch {
    return tamano.clave
  }
  return tamano.clave
}
