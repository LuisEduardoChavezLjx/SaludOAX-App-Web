import { useEffect, useState } from 'react'
import { Save, UserPlus, X } from 'lucide-react'
import axiosClient from '../api/axiosClient'
import Modal from './Modal'
import Boton from './Boton'
import Alerta from './Alerta'
import CampoTexto from './CampoTexto'
import CampoSeleccion from './CampoSeleccion'

const PASSWORD_REGEX = /^(?=.*[A-Z])(?=.*[0-9])(?=.*[^A-Za-z0-9]).{8,}$/
const ID_FORMULARIO = 'form-nuevo-usuario'
const MENSAJE_PASSWORD = 'Mínimo 8 caracteres, una mayúscula, un número y un carácter especial.'
export const OPCIONES_ROL = [
  { valor: 'MEDICO', texto: 'Médico' },
  { valor: 'PACIENTE', texto: 'Paciente' },
  { valor: 'ADMIN', texto: 'Administrador' },
]
const FORMULARIO_VACIO = { rol: '', nombre: '', email: '', password: '', cedula: '', consultorio: '' }

export function ModalNuevoUsuario({ abierto, onCerrar, onCreado, datosIniciales = null }) {
  const editando = datosIniciales !== null
  const [form, setForm] = useState(FORMULARIO_VACIO)
  const [errores, setErrores] = useState({})
  const [errorGeneral, setErrorGeneral] = useState('')
  const [cargando, setCargando] = useState(false)

  useEffect(() => {
    if (!abierto) return
    setForm(datosIniciales
      ? { ...FORMULARIO_VACIO, rol: datosIniciales.rol, nombre: datosIniciales.nombre, email: datosIniciales.email }
      : FORMULARIO_VACIO)
    setErrores({})
    setErrorGeneral('')
  }, [abierto, datosIniciales])

  function actualizar(campo, valor) {
    setForm((f) => ({ ...f, [campo]: valor }))
    setErrores((e) => ({ ...e, [campo]: '' }))
  }

  function validar() {
    const nuevos = {}
    if (!editando && !form.rol) nuevos.rol = 'Seleccione un rol'
    if (!form.nombre.trim()) nuevos.nombre = 'El nombre es obligatorio.'
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email.trim())) nuevos.email = 'Correo inválido. Ejemplo: nombre@correo.com'
    if ((!editando || form.password) && !PASSWORD_REGEX.test(form.password)) nuevos.password = MENSAJE_PASSWORD
    setErrores(nuevos)
    return Object.keys(nuevos).length === 0
  }

  async function manejarEnvio(evento) {
    evento.preventDefault()
    setErrorGeneral('')
    if (!validar()) return

    setCargando(true)
    try {
      if (editando) {
        await axiosClient.put(`/admin/usuarios/${datosIniciales.id}`, {
          nombre: form.nombre, email: form.email, password: form.password || undefined,
        })
      } else {
        await axiosClient.post('/admin/usuarios', form)
      }
      onCreado()
    } catch (error) {
      setErrorGeneral(error.response?.data?.mensaje || 'No se pudo guardar el usuario.')
    } finally {
      setCargando(false)
    }
  }

  const etiquetaRol = OPCIONES_ROL.find((o) => o.valor === form.rol)?.texto || form.rol

  return (
    <Modal
      abierto={abierto}
      onCerrar={onCerrar}
      titulo={editando ? 'Editar usuario' : 'Nuevo usuario'}
      descripcion={editando ? 'El rol no se puede cambiar desde aquí.' : 'La cuenta y el perfil se crean en una sola operación.'}
      pie={(
        <>
          <Boton variante="neutro" icono={X} onClick={onCerrar} ancho="movil">Cancelar</Boton>
          <Boton type="submit" form={ID_FORMULARIO} icono={editando ? Save : UserPlus} cargando={cargando}
                 textoCargando="Guardando…" ancho="movil">
            {editando ? 'Guardar cambios' : 'Crear usuario'}
          </Boton>
        </>
      )}
    >
      <form id={ID_FORMULARIO} onSubmit={manejarEnvio} className="space-y-5" noValidate>
        {editando ? (
          <div>
            <p className="mb-1.5 text-base font-bold">Rol</p>
            <p className="rounded-lg border-2 border-borde bg-superficie-alterna px-3 py-2 text-base">{etiquetaRol}</p>
          </div>
        ) : (
          <CampoSeleccion id="rol" etiqueta="Rol" instruccion="Seleccione un rol" opciones={OPCIONES_ROL}
                          valor={form.rol} onCambio={(v) => actualizar('rol', v)} error={errores.rol} />
        )}

        <CampoTexto id="nombre-nuevo" etiqueta="Nombre completo" autoComplete="off" placeholder="Dra. Silvia Ramos Ojeda"
                    value={form.nombre} onChange={(e) => actualizar('nombre', e.target.value)} error={errores.nombre} />
        <CampoTexto id="email-nuevo" etiqueta="Correo electrónico" type="email" inputMode="email" autoComplete="off"
                    value={form.email} onChange={(e) => actualizar('email', e.target.value)} error={errores.email} />

        {!editando && form.rol === 'MEDICO' && (
          <div className="grid grid-cols-1 gap-5 sm:grid-cols-2">
            <CampoTexto id="cedula" etiqueta="Cédula profesional" opcional inputMode="numeric" placeholder="12345678"
                        value={form.cedula} onChange={(e) => actualizar('cedula', e.target.value)} />
            <CampoTexto id="consultorio" etiqueta="Consultorio" opcional placeholder="5"
                        value={form.consultorio} onChange={(e) => actualizar('consultorio', e.target.value)} />
          </div>
        )}

        <CampoTexto id="password-nuevo" etiqueta={editando ? 'Nueva contraseña' : 'Contraseña inicial'} opcional={editando}
                    type="password" autoComplete="new-password" value={form.password}
                    onChange={(e) => actualizar('password', e.target.value)} error={errores.password}
                    ayuda={editando ? 'Déjela en blanco para no cambiarla.' : MENSAJE_PASSWORD} />

        {errorGeneral && <Alerta tipo="error" titulo="No se pudo guardar">{errorGeneral}</Alerta>}
      </form>
    </Modal>
  )
}
