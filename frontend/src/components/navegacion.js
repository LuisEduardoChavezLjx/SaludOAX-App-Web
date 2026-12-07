import { CalendarDays, CalendarPlus, ClipboardList, HeartPulse, Stethoscope, Timer, Users } from 'lucide-react'

export const NAVEGACION_POR_ROL = {
  PACIENTE: [
    { to: '/mis-citas', etiqueta: 'Mis citas', corta: 'Mis citas', icono: ClipboardList },
    { to: '/agendar-cita', etiqueta: 'Agendar cita', corta: 'Agendar', icono: CalendarPlus },
    { to: '/mi-espera', etiqueta: 'Mi turno', corta: 'Mi turno', icono: Timer },
    { to: '/salud', etiqueta: 'Mis datos de salud', corta: 'Mis datos', icono: HeartPulse },
  ],
  MEDICO: [
    { to: '/medico/agenda', etiqueta: 'Agenda del día', corta: 'Agenda', icono: CalendarDays },
    { to: '/medico/sala-espera', etiqueta: 'Sala de espera', corta: 'Sala de espera', icono: Users },
  ],
  ADMIN: [
    { to: '/admin/usuarios', etiqueta: 'Usuarios', corta: 'Usuarios', icono: Users },
    { to: '/admin/medicos', etiqueta: 'Médicos y horarios', corta: 'Médicos', icono: Stethoscope },
  ],
}

export const ETIQUETAS_ROL = {
  PACIENTE: 'Paciente',
  MEDICO: 'Médico',
  ADMIN: 'Administración',
}
