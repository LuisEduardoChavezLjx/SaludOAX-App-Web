import { useState } from 'react'
import { useParams, useNavigate } from 'react-router-dom'
import { ArrowLeft, KeyRound } from 'lucide-react'
import axiosClient from '../api/axiosClient'
import PantallaAcceso from '../components/PantallaAcceso'
import CampoTexto from '../components/CampoTexto'
import Boton from '../components/Boton'
import Alerta from '../components/Alerta'
import { ListaReglasPassword, REGLAS_PASSWORD } from './Register'

export default function RestablecerPassword() {
  const { token } = useParams()
  const navegar = useNavigate()

  const [contrasena, setContrasena] = useState('')
  const [confirmar, setConfirmar] = useState('')
  const [errores, setErrores] = useState({})
  const [errorGeneral, setErrorGeneral] = useState('')
  const [cargando, setCargando] = useState(false)

  async function manejarEnvio(evento) {
    evento.preventDefault()
    setErrorGeneral('')
    const nuevos = {}
    if (!REGLAS_PASSWORD.every((r) => r.test(contrasena))) nuevos.contrasena = 'La contraseña no cumple los requisitos.'
    if (contrasena !== confirmar) nuevos.confirmar = 'Las contraseñas no coinciden. Escríbalas de nuevo.'
    setErrores(nuevos)
    if (Object.keys(nuevos).length > 0) return

    setCargando(true)
    try {
      await axiosClient.post('/auth/restablecer', { token, nuevaPassword: contrasena })
      navegar('/login', { replace: true })
    } catch (error) {
      setErrorGeneral(error.response?.data?.mensaje || 'El enlace expiró o no es válido.')
    } finally {
      setCargando(false)
    }
  }

  return (
    <PantallaAcceso titulo="Restablecer contraseña" descripcion="Escriba su nueva contraseña. Debe ser distinta a la anterior.">
      <form onSubmit={manejarEnvio} className="space-y-5" noValidate>
        <div>
          <CampoTexto id="password" etiqueta="Nueva contraseña" type="password" autoComplete="new-password"
                      value={contrasena} onChange={(e) => setContrasena(e.target.value)} error={errores.contrasena} />
          <ListaReglasPassword contrasena={contrasena} />
        </div>
        <CampoTexto id="password2" etiqueta="Confirmar contraseña" type="password" autoComplete="new-password"
                    value={confirmar} onChange={(e) => setConfirmar(e.target.value)} error={errores.confirmar} />

        {errorGeneral && <Alerta tipo="error" titulo="No se pudo restablecer">{errorGeneral}</Alerta>}

        <Boton type="submit" icono={KeyRound} cargando={cargando} textoCargando="Guardando…" ancho="completo">
          Restablecer contraseña
        </Boton>
      </form>

      <Boton to="/login" variante="secundario" icono={ArrowLeft} ancho="completo" className="mt-6">
        Volver a iniciar sesión
      </Boton>
    </PantallaAcceso>
  )
}
