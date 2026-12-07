import { ClipboardList, CircleCheck, OctagonAlert, Siren, TriangleAlert } from 'lucide-react'

export const NIVELES_TRIAJE = [
  {
    clave: 'ROJO', nivel: 1, nombre: 'Inmediata', etiqueta: 'Inmediata (valorar traslado a urgencias)', color: 'rojo', duracionMin: 40,
    icono: Siren, clases: 'bg-triaje-rojo text-triaje-rojo-texto border-triaje-rojo',
    descripcion: 'Su vida puede estar en riesgo. Se atiende de inmediato y se valora enviarlo a urgencias.',
  },
  {
    clave: 'NARANJA', nivel: 2, nombre: 'Muy urgente', etiqueta: 'Muy urgente', color: 'naranja', duracionMin: 40,
    icono: OctagonAlert, clases: 'bg-triaje-naranja text-triaje-naranja-texto border-texto',
    descripcion: 'Necesita atención lo antes posible.',
  },
  {
    clave: 'AMARILLO', nivel: 3, nombre: 'Urgente', etiqueta: 'Urgente', color: 'amarillo', duracionMin: 25,
    icono: TriangleAlert, clases: 'bg-triaje-amarillo text-triaje-amarillo-texto border-texto',
    descripcion: 'Necesita atención pronto, pero puede esperar un poco.',
  },
  {
    clave: 'VERDE', nivel: 4, nombre: 'Poco urgente', etiqueta: 'Poco urgente', color: 'verde', duracionMin: 15,
    icono: CircleCheck, clases: 'bg-triaje-verde text-triaje-verde-texto border-triaje-verde',
    descripcion: 'Puede esperar su turno sin riesgo.',
  },
  {
    clave: 'AZUL', nivel: 5, nombre: 'No urgente', etiqueta: 'No urgente (control o trámite)', color: 'azul', duracionMin: 10,
    icono: ClipboardList, clases: 'bg-triaje-azul text-triaje-azul-texto border-triaje-azul',
    descripcion: 'Consulta de control, resurtido de receta o trámite.',
  },
]

export function nivelTriaje(clave) {
  return NIVELES_TRIAJE.find((n) => n.clave === clave) || null
}

export const OPCIONES_TRIAJE = NIVELES_TRIAJE.map((n) => ({ valor: n.clave, texto: `${n.nivel}. ${n.etiqueta}` }))
