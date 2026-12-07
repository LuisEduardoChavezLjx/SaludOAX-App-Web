import { Activity, Apple, Baby, Brain, HeartPulse, ShieldPlus, Smile, Stethoscope, Syringe } from 'lucide-react'
import { PALETA_ESPECIALIDADES, PALETA_RESPALDO } from './paletaEspecialidades'

const ICONOS = {
  'medicina general': Stethoscope,
  pediatria: Baby,
  'ginecologia y obstetricia': HeartPulse,
  ginecologia: HeartPulse,
  odontologia: Smile,
  nutricion: Apple,
  psicologia: Brain,
  'medicina preventiva': ShieldPlus,
  enfermeria: Syringe,
}

export function normalizarNombre(nombre) {
  return String(nombre || '')
    .normalize('NFD')
    .replace(/[̀-ͯ]/g, '')
    .toLowerCase()
    .trim()
    .replace(/\s+/g, ' ')
}

export function indiceRespaldo(nombreNormalizado, total = PALETA_RESPALDO.length) {
  let hash = 5381
  for (const caracter of nombreNormalizado) {
    hash = ((hash * 33) ^ caracter.codePointAt(0)) >>> 0
  }
  return hash % total
}

export function estiloEspecialidad(nombre) {
  const clave = normalizarNombre(nombre)
  const conocida = PALETA_ESPECIALIDADES.find((p) => p.nombre === clave)
  if (conocida) {
    return { fondo: conocida.fondo, texto: conocida.texto, icono: ICONOS[clave], respaldo: false }
  }
  const respaldo = PALETA_RESPALDO[indiceRespaldo(clave)]
  return { fondo: respaldo.fondo, texto: respaldo.texto, icono: Activity, respaldo: true }
}
