const REGEX_EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const REGEX_PASSWORD_SEGURA = /^(?=.*[A-Z])(?=.*[0-9])(?=.*[^A-Za-z0-9]).{8,}$/;

export function validarFormularioAcceso({ email, contrasena }) {
  const errores = {};

  if (!email || !email.trim()) {
    errores.email = 'El correo es obligatorio.';
  } else if (!REGEX_EMAIL.test(email.trim())) {
    errores.email = 'Correo inválido. Ejemplo: nombre@correo.com';
  }

  if (!contrasena || !contrasena.trim()) {
    errores.contrasena = 'La contraseña es obligatoria.';
  } else if (!REGEX_PASSWORD_SEGURA.test(contrasena)) {
    errores.contrasena =
      'Debe tener mínimo 8 caracteres, una mayúscula, un número y un carácter especial.';
  }

  return errores;
}

export function tieneErrores(errores) {
  return Object.keys(errores).length > 0;
}
export const RANGOS_VITALES = {
  pesoKg: { min: 1, max: 400, mensaje: 'El peso debe estar entre 1 y 400 kg.' },
  presionSistolica: { min: 50, max: 300, mensaje: 'La presión sistólica debe estar entre 50 y 300 mmHg.' },
  presionDiastolica: { min: 30, max: 200, mensaje: 'La presión diastólica debe estar entre 30 y 200 mmHg.' },
};

export const LONGITUD_MAXIMA_MOTIVO = 500;

export function validarSignosVitales(valores) {
  const errores = {};
  for (const [campo, rango] of Object.entries(RANGOS_VITALES)) {
    const crudo = valores[campo];
    if (crudo === undefined || crudo === null || String(crudo).trim() === '') continue;
    const numero = Number(crudo);
    if (!Number.isFinite(numero) || numero < rango.min || numero > rango.max) {
      errores[campo] = rango.mensaje;
    }
  }
  if (!errores.presionSistolica && !errores.presionDiastolica
      && String(valores.presionSistolica ?? '').trim() !== ''
      && String(valores.presionDiastolica ?? '').trim() !== ''
      && Number(valores.presionDiastolica) >= Number(valores.presionSistolica)) {
    errores.presionDiastolica = 'La presión diastólica debe ser menor que la sistólica.';
  }
  if ((valores.contextoSalud || '').length > LONGITUD_MAXIMA_MOTIVO) {
    errores.contextoSalud = `El motivo no puede superar ${LONGITUD_MAXIMA_MOTIVO} caracteres.`;
  }
  return errores;
}

export function numeroOpcional(valor) {
  if (valor === undefined || valor === null || String(valor).trim() === '') return null;
  return Number(valor);
}
