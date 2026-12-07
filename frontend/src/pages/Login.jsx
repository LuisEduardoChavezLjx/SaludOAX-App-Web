import { useState } from 'react'
import { Navigate, useNavigate, Link } from 'react-router-dom'
import { Eye, EyeOff, LogIn, Mail, Lock } from 'lucide-react'
import { useAuth } from '../context/AuthContext'
import { validarFormularioAcceso, tieneErrores } from '../utilidades/validaciones'
import PantallaAcceso from '../components/PantallaAcceso'
import CampoTexto from '../components/CampoTexto'
import Boton from '../components/Boton'
import Alerta from '../components/Alerta'

export default function Login() {
  const { user, cargando, login } = useAuth()
  const navegar = useNavigate()

  const [email, setEmail] = useState('')
  const [contrasena, setContrasena] = useState('')
  const [mostrarContrasena, setMostrarContrasena] = useState(false)
  const [erroresCampos, setErroresCampos] = useState({})
  const [errorGeneral, setErrorGeneral] = useState('')

  if (user) return <Navigate to="/" replace />

  async function manejarEnvio(evento) {
    evento.preventDefault()
    setErrorGeneral('')
    const erroresEncontrados = validarFormularioAcceso({ email, contrasena })
    setErroresCampos(erroresEncontrados)
    if (tieneErrores(erroresEncontrados)) return

    try {
      await login(email.trim(), contrasena)
      navegar('/', { replace: true })
    } catch (error) {
      setErrorGeneral(error.message)
    }
  }

  return (
    <PantallaAcceso titulo="Iniciar sesión" descripcion="Escriba su correo y su contraseña para entrar.">
      <form onSubmit={manejarEnvio} className="space-y-5" noValidate>
        <CampoTexto id="email" etiqueta="Correo electrónico" type="email" inputMode="email" autoComplete="email"
                    icono={Mail} value={email} onChange={(e) => setEmail(e.target.value)} error={erroresCampos.email} />

        <div>
          <CampoTexto id="password" etiqueta="Contraseña" type={mostrarContrasena ? 'text' : 'password'}
                      autoComplete="current-password" icono={Lock} value={contrasena}
                      onChange={(e) => setContrasena(e.target.value)} error={erroresCampos.contrasena} />
          <Boton variante="neutro" icono={mostrarContrasena ? EyeOff : Eye} className="mt-2"
                 aria-pressed={mostrarContrasena} onClick={() => setMostrarContrasena((v) => !v)}>
            {mostrarContrasena ? 'Ocultar contraseña' : 'Mostrar contraseña'}
          </Boton>
        </div>

        {errorGeneral && <Alerta tipo="error" titulo="No se pudo iniciar sesión">{errorGeneral}</Alerta>}

        <Boton type="submit" icono={LogIn} cargando={cargando} textoCargando="Entrando…" ancho="completo">
          Iniciar sesión
        </Boton>
      </form>

      <div className="mt-6 space-y-3 text-base">
        <p>
          <Link to="/recuperar" className="font-bold text-primario underline underline-offset-4">¿Olvidó su contraseña?</Link>
        </p>
        <p className="text-texto-suave">
          ¿Aún no tiene cuenta?{' '}
          <Link to="/register" className="font-bold text-primario underline underline-offset-4">Crear cuenta de paciente</Link>
        </p>
      </div>
    </PantallaAcceso>
  )
}
