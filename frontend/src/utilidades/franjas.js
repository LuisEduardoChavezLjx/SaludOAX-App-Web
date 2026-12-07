import { fechaLocalISO } from './fechas';

export const MINUTOS_ANTICIPACION_MINIMA = 15;

export function franjasLibres(franjas, fecha, ahora = new Date()) {
  const esHoy = fecha === fechaLocalISO(ahora);
  const minutoMinimo = ahora.getHours() * 60 + ahora.getMinutes() + MINUTOS_ANTICIPACION_MINIMA
    + (ahora.getSeconds() > 0 || ahora.getMilliseconds() > 0 ? 1 : 0);
  return (franjas || [])
    .filter((f) => f.disponible)
    .map((f) => f.hora.slice(0, 5))
    .filter((hora) => {
      if (!esHoy) return true;
      const [h, m] = hora.split(':').map(Number);
      return h * 60 + m >= minutoMinimo;
    });
}

export function mensajeSinHorarios(fecha, ahora = new Date()) {
  return fecha === fechaLocalISO(ahora)
    ? 'Ya no hay horarios disponibles para hoy. Seleccione otra fecha.'
    : 'No hay horarios disponibles para esta fecha';
}

export function construirFechaHora(fecha, hora) {
  return `${fecha}T${hora.slice(0, 5)}:00`;
}

export function etiquetaOrigen(estimacion) {
  if (!estimacion || !estimacion.origen) return null;
  if (estimacion.confirmada) return 'Confirmada por el médico';
  return estimacion.origen === 'IA' ? 'IA' : 'Respaldo';
}
