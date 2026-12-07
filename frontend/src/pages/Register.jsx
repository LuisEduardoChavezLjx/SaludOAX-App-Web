import { useState } from 'react'
import { Navigate, useNavigate, Link } from 'react-router-dom'
import { Check, Mail, UserPlus, X } from 'lucide-react'
import { useAuth } from '../context/AuthContext'
import PantallaAcceso from '../components/PantallaAcceso'
import CampoTexto from '../components/CampoTexto'
import Boton from '../components/Boton'
import Alerta from '../components/Alerta'

const REGEX_EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
export const REGLAS_PASSWORD = [
  { texto: 'Mínimo 8 caracteres', test: (p) => p.length >= 8 },
  { texto: 'Una letra mayúscula', test: (p) => /[A-Z]/.test(p) },
  { texto: 'Un número', test: (p) => /[0-9]/.test(p) },
  { texto: 'Un carácter especial (por ejemplo ! # $ %)', test: (p) => /[^A-Za-z0-9]/.test(p) },
]

export function ListaReglasPassword({ contrasena }) {
  return (
    <ul className="mt-2 space-y-1.5 text-base" aria-live="polite">
      {REGLAS_PASSWORD.map((regla) => {
        const cumple = regla.test(contrasena)
        const Icono = cumple ? Check : X
        return (
          <li key={regla.texto} className={`flex items-center gap-2 font-bold ${cumple ? 'text-exito' : 'text-peligro'}`}>
            <Icono className="h-5 w-5 shrink-0" aria-hidden="true" />
            <span>{regla.texto}</span>
            <span className="sr-only">{cumple ? ': cumple' : ': falta'}</span>
          </li>
        )
      })}
    </ul>
  )
}

export default function Register() {
  const { user, cargando, register } = useAuth()
  const navegar = useNavigate()

  const [email, setEmail] = useState('')
  const [contrasena, setContrasena] = useState('')
  const [confirmar, setConfirmar] = useState('')
  const [errores, setErrores] = useState({})
  const [errorGeneral, setErrorGeneral] = useState('')

  if (user) return <Navigate to="/" replace />

  async function manejarEnvio(evento) {
    evento.preventDefault()
    setErrorGeneral('')
    const nuevos = {}
    if (!REGEX_EMAIL.test(email.trim())) nuevos.email = 'Escriba un correo válido. Ejemplo: nombre@correo.com'
    if (!REGLAS_PASSWORD.every((regla) => regla.test(contrasena))) nuevos.contrasena = 'La contraseña no cumple los requisitos.'
    if (contrasena !== confirmar) nuevos.confirmar = 'Las contraseñas no coinciden.'
    setErrores(nuevos)
    if (Object.keys(nuevos).length > 0) return

    try {
      await register(email.trim(), contrasena, 'PACIENTE')
      navegar('/', { replace: true })
    } catch (error) {
      setErrorGeneral(error.response?.data?.mensaje || error.message)
    }
  }

  return (
    <PantallaAcceso titulo="Crear cuenta" descripcion="El registro crea una cuenta de paciente.">
      <form onSubmit={manejarEnvio} className="space-y-5" noValidate>
        <CampoTexto id="email" etiqueta="Correo electrónico" type="email" inputMode="email" autoComplete="email"
                    icono={Mail} value={email} onChange={(e) => setEmail(e.target.value)}
                    ayuda="Lo usará para entrar al sistema." error={errores.email} />
        <div>
          <CampoTexto id="password" etiqueta="Contraseña" type="password" autoComplete="new-password"
                      value={contrasena} onChange={(e) => setContrasena(e.target.value)} error={errores.contrasena} />
          <ListaReglasPassword contrasena={contrasena} />
        </div>
        <CampoTexto id="password2" etiqueta="Confirmar contraseña" type="password" autoComplete="new-password"
                    value={confirmar} onChange={(e) => setConfirmar(e.target.value)} error={errores.confirmar} />

        {errorGeneral && <Alerta tipo="error" titulo="No se pudo crear la cuenta">{errorGeneral}</Alerta>}

        <Boton type="submit" icono={UserPlus} cargando={cargando} textoCargando="Creando cuenta…" ancho="completo">
          Crear cuenta
        </Boton>
      </form>

      <p className="mt-6 text-base text-texto-suave">
        ¿Ya tiene cuenta?{' '}
        <Link to="/login" className="font-bold text-primario underline underline-offset-4">Iniciar sesión</Link>
      </p>
    </PantallaAcceso>
  )
}
