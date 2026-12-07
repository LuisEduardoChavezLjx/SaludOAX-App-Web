import { readFileSync } from 'node:fs'
import { fileURLToPath } from 'node:url'

const AA_TEXTO = 4.5
const AA_GRANDE_O_INTERFAZ = 3

const css = readFileSync(fileURLToPath(new URL('../src/index.css', import.meta.url)), 'utf8')
const tokens = Object.fromEntries(
  [...css.matchAll(/--color-([a-z0-9-]+):\s*(#[0-9a-fA-F]{6})\s*;/g)].map(([, nombre, valor]) => [nombre, valor])
)

const PAREJAS_TOKENS = [
  ['texto', 'superficie', AA_TEXTO],
  ['texto', 'fondo', AA_TEXTO],
  ['texto', 'superficie-alterna', AA_TEXTO],
  ['texto', 'primario-suave', AA_TEXTO],
  ['texto-suave', 'superficie', AA_TEXTO],
  ['texto-suave', 'fondo', AA_TEXTO],
  ['texto-suave', 'superficie-alterna', AA_TEXTO],
  ['superficie', 'primario', AA_TEXTO],
  ['superficie', 'primario-oscuro', AA_TEXTO],
  ['primario', 'superficie', AA_TEXTO],
  ['primario', 'fondo', AA_TEXTO],
  ['primario', 'primario-suave', AA_TEXTO],
  ['acento', 'superficie', AA_TEXTO],
  ['acento', 'fondo', AA_TEXTO],
  ['superficie', 'peligro', AA_TEXTO],
  ['superficie', 'peligro-oscuro', AA_TEXTO],
  ['peligro', 'superficie', AA_TEXTO],
  ['peligro', 'peligro-suave', AA_TEXTO],
  ['exito', 'superficie', AA_TEXTO],
  ['exito', 'exito-suave', AA_TEXTO],
  ['superficie', 'advertencia', AA_TEXTO],
  ['superficie', 'advertencia-oscuro', AA_TEXTO],
  ['advertencia', 'superficie', AA_TEXTO],
  ['advertencia', 'advertencia-suave', AA_TEXTO],
  ['info', 'superficie', AA_TEXTO],
  ['info', 'info-suave', AA_TEXTO],
  ['neutro', 'neutro-suave', AA_TEXTO],
  ['superficie', 'neutro', AA_TEXTO],
  ['borde-control', 'superficie', AA_GRANDE_O_INTERFAZ],
  ['borde-control', 'fondo', AA_GRANDE_O_INTERFAZ],
  ['foco', 'superficie', AA_GRANDE_O_INTERFAZ],
  ['foco', 'fondo', AA_GRANDE_O_INTERFAZ],
  ['triaje-rojo-texto', 'triaje-rojo', AA_TEXTO],
  ['triaje-naranja-texto', 'triaje-naranja', AA_TEXTO],
  ['triaje-amarillo-texto', 'triaje-amarillo', AA_TEXTO],
  ['triaje-verde-texto', 'triaje-verde', AA_TEXTO],
  ['triaje-azul-texto', 'triaje-azul', AA_TEXTO],
]

function canal(valor) {
  const c = valor / 255
  return c <= 0.03928 ? c / 12.92 : ((c + 0.055) / 1.055) ** 2.4
}

function luminancia(hex) {
  const n = parseInt(hex.slice(1), 16)
  return 0.2126 * canal((n >> 16) & 255) + 0.7152 * canal((n >> 8) & 255) + 0.0722 * canal(n & 255)
}

export function contraste(hexA, hexB) {
  const [a, b] = [luminancia(hexA), luminancia(hexB)].sort((x, y) => y - x)
  return (a + 0.05) / (b + 0.05)
}

async function parejasAdicionales() {
  const adicionales = []
  try {
    const { TODAS_LAS_PALETAS_ESPECIALIDAD } = await import('../src/utilidades/paletaEspecialidades.js')
    for (const p of TODAS_LAS_PALETAS_ESPECIALIDAD) {
      adicionales.push([`especialidad ${p.nombre}`, p.texto, p.fondo, AA_TEXTO])
    }
  } catch (error) {
    if (error.code !== 'ERR_MODULE_NOT_FOUND') throw error
  }
  return adicionales
}

const filas = []
for (const [texto, fondo, minimo] of PAREJAS_TOKENS) {
  if (!tokens[texto] || !tokens[fondo]) {
    filas.push({ pareja: `${texto} / ${fondo}`, razon: NaN, minimo, ok: false, nota: 'token inexistente' })
    continue
  }
  const razon = contraste(tokens[texto], tokens[fondo])
  filas.push({ pareja: `${texto} / ${fondo}`, razon, minimo, ok: razon >= minimo })
}
for (const [nombre, texto, fondo, minimo] of await parejasAdicionales()) {
  const razon = contraste(texto, fondo)
  filas.push({ pareja: nombre, razon, minimo, ok: razon >= minimo })
}

for (const f of filas) {
  const estado = f.ok ? 'OK   ' : 'FALLA'
  const razon = Number.isNaN(f.razon) ? '  -  ' : f.razon.toFixed(2).padStart(5)
  console.log(`${estado} ${razon}:1 (min ${f.minimo}:1)  ${f.pareja}${f.nota ? ' - ' + f.nota : ''}`)
}

const fallas = filas.filter((f) => !f.ok)
console.log(`\n${filas.length - fallas.length} de ${filas.length} parejas cumplen WCAG 2.2 AA.`)
if (fallas.length > 0) process.exit(1)
