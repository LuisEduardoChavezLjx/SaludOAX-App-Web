import { fechaLocalISO } from './fechas';

export function franjasLibres(franjas, fecha, ahora = new Date()) {
  const esHoy = fecha === fechaLocalISO(ahora);
  const minutosAhora = ahora.getHours() * 60 + ahora.getMinutes();
  return (franjas || [])
    .filter((f) => f.disponible)
    .map((f) => f.hora.slice(0, 5))
    .filter((hora) => {
      if (!esHoy) return true;
      const [h, m] = hora.split(':').map(Number);
      return h * 60 + m > minutosAhora;
    });
}

export function construirFechaHora(fecha, hora) {
  return `${fecha}T${hora.slice(0, 5)}:00`;
}

export function etiquetaOrigen(estimacion) {
  if (!estimacion || !estimacion.origen) return null;
  if (estimacion.confirmada) return 'Confirmada por el médico';
  return estimacion.origen === 'IA' ? 'IA' : 'Respaldo';
}
