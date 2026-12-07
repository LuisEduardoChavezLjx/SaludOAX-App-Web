import { useState, useEffect } from 'react'
import { Plus, Save, Trash2, UserPlus, X } from 'lucide-react'
import axiosClient from '../api/axiosClient'
import { listarEspecialidades } from '../api/especialidadService'
import Modal from './Modal'
import Boton from './Boton'
import Alerta from './Alerta'
import CampoTexto from './CampoTexto'
import CampoSeleccion from './CampoSeleccion'
import EtiquetaEspecialidad from './EtiquetaEspecialidad'

const ID_FORMULARIO = 'form-medico'
const PASSWORD_REGEX = /^(?=.*[A-Z])(?=.*[0-9])(?=.*[^A-Za-z0-9]).{8,}$/
const OPCIONES_DIA = [
  { valor: 'LUNES', texto: 'Lunes' },
  { valor: 'MARTES', texto: 'Martes' },
  { valor: 'MIERCOLES', texto: 'Miércoles' },
  { valor: 'JUEVES', texto: 'Jueves' },
  { valor: 'VIERNES', texto: 'Viernes' },
  { valor: 'SABADO', texto: 'Sábado' },
  { valor: 'DOMINGO', texto: 'Domingo' },
]
const FORMULARIO_VACIO = { nombre: '', email: '', password: '', cedula: '', consultorio: '', especialidades: [], horarios: [] }

export function ModalNuevoMedico({ abierto, onCerrar, onGuardado, datosIniciales = null }) {
  const [form, setForm] = useState(FORMULARIO_VACIO)
  const [catalogoEspecialidades, setCatalogoEspecialidades] = useState([])
  const [errores, setErrores] = useState({})
  const [errorGeneral, setErrorGeneral] = useState('')
  const [cargando, setCargando] = useState(false)
  const editando = datosIniciales !== null

  useEffect(() => {
    if (!abierto) return
    setErrores({})
    setErrorGeneral('')
    listarEspecialidades().then(setCatalogoEspecialidades).catch(() => setCatalogoEspecialidades([]))
    setForm(datosIniciales
      ? {
          nombre: datosIniciales.nombre || '',
          email: datosIniciales.email || '',
          password: '',
          cedula: datosIniciales.cedula || '',
          consultorio: datosIniciales.consultorio || '',
          especialidades: datosIniciales.especialidadesAdicionales?.map((e) => e.id) || [],
          horarios: datosIniciales.horarios?.map((h) => ({
            diaSemana: h.diaSemana,
            horaInicio: h.horaInicio.slice(0, 5),
            horaFin: h.horaFin.slice(0, 5),
          })) || [],
        }
      : FORMULARIO_VACIO)
  }, [abierto, datosIniciales])

  function actualizar(campo, valor) {
    setForm((f) => ({ ...f, [campo]: valor }))
    setErrores((e) => ({ ...e, [campo]: '' }))
  }

  function actualizarHorario(indice, campo, valor) {
    setForm((f) => ({ ...f, horarios: f.horarios.map((h, i) => (i === indice ? { ...h, [campo]: valor } : h)) }))
  }

  function alternarEspecialidad(id, marcada) {
    actualizar('especialidades', marcada ? [...form.especialidades, id] : form.especialidades.filter((e) => e !== id))
  }

  function validar() {
    const nuevos = {}
    if (!form.nombre.trim()) nuevos.nombre = 'El nombre es obligatorio.'
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email.trim())) nuevos.email = 'Correo inválido. Ejemplo: nombre@correo.com'
    if (!editando && !PASSWORD_REGEX.test(form.password)) {
      nuevos.password = 'Mínimo 8 caracteres, una mayúscula, un número y un carácter especial.'
    }
    if (!editando && !form.cedula.trim()) nuevos.cedula = 'La cédula profesional es obligatoria.'
    if (!form.consultorio.trim()) nuevos.consultorio = 'El consultorio es obligatorio.'
    if (form.especialidades.length === 0) nuevos.especialidades = 'Seleccione al menos una especialidad.'
    if (form.horarios.some((h) => !h.diaSemana || !h.horaInicio || !h.horaFin || h.horaFin <= h.horaInicio)) {
      nuevos.horarios = 'Cada horario necesita día, hora de inicio y una hora de fin posterior.'
    }
    setErrores(nuevos)
    return Object.keys(nuevos).length === 0
  }

  async function manejarEnvio(evento) {
    evento.preventDefault()
    setErrorGeneral('')
    if (!validar()) return

    setCargando(true)
    try {
      const payload = { ...form, rol: 'MEDICO' }
      if (editando) {
        await axiosClient.put(`/admin/medicos/${datosIniciales.id}`, payload)
      } else {
        await axiosClient.post('/admin/medicos', payload)
      }
      onGuardado()
    } catch (error) {
      setErrorGeneral(error.response?.data?.mensaje || 'No se pudo guardar el médico.')
    } finally {
      setCargando(false)
    }
  }

  return (
    <Modal
      abierto={abierto}
      onCerrar={onCerrar}
      titulo={editando ? 'Editar médico' : 'Nuevo médico'}
      descripcion="Todos los campos son obligatorios salvo los horarios."
      anchoMaximo="max-w-3xl"
      pie={(
        <>
          <Boton variante="neutro" icono={X} onClick={onCerrar} ancho="movil">Cancelar</Boton>
          <Boton type="submit" form={ID_FORMULARIO} icono={editando ? Save : UserPlus} cargando={cargando}
                 textoCargando="Guardando…" ancho="movil">
            {editando ? 'Guardar cambios' : 'Crear médico'}
          </Boton>
        </>
      )}
    >
      <form id={ID_FORMULARIO} onSubmit={manejarEnvio} className="space-y-6" noValidate>
        <CampoTexto id="nombre-medico" etiqueta="Nombre completo" placeholder="Dra. Ana Gómez López" autoComplete="off"
                    value={form.nombre} onChange={(e) => actualizar('nombre', e.target.value)} error={errores.nombre} />
        <CampoTexto id="email-medico" etiqueta="Correo electrónico" type="email" inputMode="email" autoComplete="off"
                    value={form.email} onChange={(e) => actualizar('email', e.target.value)} error={errores.email} />

        {!editando && (
          <>
            <CampoTexto id="password-medico" etiqueta="Contraseña inicial" type="password" autoComplete="new-password"
                        value={form.password} onChange={(e) => actualizar('password', e.target.value)} error={errores.password}
                        ayuda="Mínimo 8 caracteres, una mayúscula, un número y un carácter especial." />
            <CampoTexto id="cedula-medico" etiqueta="Cédula profesional" inputMode="numeric" placeholder="12345678"
                        value={form.cedula} onChange={(e) => actualizar('cedula', e.target.value)} error={errores.cedula} />
          </>
        )}
        <CampoTexto id="consultorio-medico" etiqueta="Consultorio" placeholder="5"
                    value={form.consultorio} onChange={(e) => actualizar('consultorio', e.target.value)} error={errores.consultorio} />

        <fieldset aria-describedby={errores.especialidades ? 'error-especialidades' : undefined}>
          <legend className="mb-2 text-base font-bold">Especialidades</legend>
          {catalogoEspecialidades.length === 0 ? (
            <p role="status" className="text-base text-texto-suave">No hay especialidades registradas.</p>
          ) : (
            <ul className="grid grid-cols-1 gap-2 sm:grid-cols-2">
              {catalogoEspecialidades.map((esp) => {
                const marcada = form.especialidades.includes(esp.id)
                return (
                  <li key={esp.id}>
                    <label className={`flex min-h-tactil cursor-pointer items-center gap-3 rounded-lg border-2 px-3 py-2 ${
                      marcada ? 'border-primario bg-primario-suave' : 'border-borde-control bg-superficie'
                    }`}>
                      <input type="checkbox" className="h-6 w-6 shrink-0 accent-primario" checked={marcada}
                             onChange={(e) => alternarEspecialidad(esp.id, e.target.checked)} />
                      <EtiquetaEspecialidad nombre={esp.nombre} />
                    </label>
                  </li>
                )
              })}
            </ul>
          )}
          {errores.especialidades && <p id="error-especialidades" className="mt-2 text-sm font-bold text-peligro">{errores.especialidades}</p>}
        </fieldset>

        <fieldset>
          <legend className="mb-2 text-base font-bold">Horarios de atención</legend>
          {form.horarios.length === 0 && <p className="mb-3 text-base text-texto-suave">Sin horarios definidos aún.</p>}
          <ul className="space-y-3">
            {form.horarios.map((h, i) => (
              <li key={i} className="grid grid-cols-1 gap-3 rounded-xl bg-superficie-alterna p-3 sm:grid-cols-2 md:grid-cols-[1fr_1fr_1fr_auto] md:items-end">
                <CampoSeleccion id={`dia-${i}`} etiqueta={`Día del horario ${i + 1}`} instruccion="Seleccione un día"
                                opciones={OPCIONES_DIA} valor={h.diaSemana} onCambio={(v) => actualizarHorario(i, 'diaSemana', v)} />
                <CampoTexto id={`inicio-${i}`} etiqueta="Hora de inicio" type="time" value={h.horaInicio}
                            onChange={(e) => actualizarHorario(i, 'horaInicio', e.target.value)} />
                <CampoTexto id={`fin-${i}`} etiqueta="Hora de fin" type="time" value={h.horaFin}
                            onChange={(e) => actualizarHorario(i, 'horaFin', e.target.value)} />
                <Boton variante="peligro" icono={Trash2} ancho="movil"
                       onClick={() => setForm((f) => ({ ...f, horarios: f.horarios.filter((_, j) => j !== i) }))}>
                  Quitar<span className="sr-only"> horario {i + 1}</span>
                </Boton>
              </li>
            ))}
          </ul>
          {errores.horarios && <p className="mt-2 text-sm font-bold text-peligro" role="alert">{errores.horarios}</p>}
          <Boton variante="secundario" icono={Plus} className="mt-3" ancho="movil"
                 onClick={() => setForm((f) => ({ ...f, horarios: [...f.horarios, { diaSemana: '', horaInicio: '', horaFin: '' }] }))}>
            Agregar horario
          </Boton>
        </fieldset>

        {errorGeneral && <Alerta tipo="error" titulo="No se pudo guardar">{errorGeneral}</Alerta>}
      </form>
    </Modal>
  )
}
