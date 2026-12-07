import { useState } from 'react'
import { ArrowLeft, Mail, Send } from 'lucide-react'
import axiosClient from '../api/axiosClient'
import PantallaAcceso from '../components/PantallaAcceso'
import CampoTexto from '../components/CampoTexto'
import Boton from '../components/Boton'
import Alerta from '../components/Alerta'

const REGEX_EMAIL = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

export default function RecuperarPassword() {
  const [email, setEmail] = useState('')
  const [errorCampo, setErrorCampo] = useState('')
  const [mensaje, setMensaje] = useState('')
  const [error, setError] = useState('')
  const [cargando, setCargando] = useState(false)

  async function manejarEnvio(evento) {
    evento.preventDefault()
    setMensaje('')
    setError('')
    if (!REGEX_EMAIL.test(email.trim())) {
      setErrorCampo('Escriba un correo válido. Ejemplo: nombre@correo.com')
      return
    }
    setErrorCampo('')
    setCargando(true)
    try {
      const { data } = await axiosClient.post('/auth/recuperar', { email: email.trim() })
      setMensaje(data.mensaje)
    } catch (err) {
      setError(err.response?.data?.mensaje || 'Ocurrió un error. Intente más tarde.')
    } finally {
      setCargando(false)
    }
  }

  return (
    <PantallaAcceso titulo="Recuperar contraseña" descripcion="Escriba su correo y le enviaremos las instrucciones.">
      <form onSubmit={manejarEnvio} className="space-y-5" noValidate>
        <CampoTexto id="email" etiqueta="Correo electrónico" type="email" inputMode="email" autoComplete="email"
                    icono={Mail} value={email} onChange={(e) => setEmail(e.target.value)} error={errorCampo} />
        <Boton type="submit" icono={Send} cargando={cargando} textoCargando="Enviando…" ancho="completo">
          Enviar instrucciones
        </Boton>
      </form>

      {mensaje && <Alerta tipo="exito" titulo="Correo enviado" className="mt-6">{mensaje}</Alerta>}
      {error && <Alerta tipo="error" titulo="No se pudo enviar" className="mt-6">{error}</Alerta>}

      <Boton to="/login" variante="secundario" icono={ArrowLeft} ancho="completo" className="mt-6">
        Volver a iniciar sesión
      </Boton>
    </PantallaAcceso>
  )
}
