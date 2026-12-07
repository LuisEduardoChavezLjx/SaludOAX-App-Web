import { useState, useEffect } from 'react'
import { useNavigate } from 'react-router-dom'
import { ArrowLeft, Calendar, CalendarPlus, ClipboardList, Clock, Stethoscope, X } from 'lucide-react'
import { crearCita } from '../api/citaService'
import { listarMedicos, obtenerDisponibilidad } from '../api/medicoService'
import { obtenerMiPerfil } from '../api/pacienteService'
import Layout from '../components/Layout'
import Boton from '../components/Boton'
import Alerta from '../components/Alerta'
import CampoSeleccion, { validarSeleccion } from '../components/CampoSeleccion'
import CampoTexto from '../components/CampoTexto'
import EtiquetaEspecialidad from '../components/EtiquetaEspecialidad'
import LoadingSpinner from '../components/LoadingSpinner'
import { fechaLocalISO } from '../utilidades/fechas'
import { franjasLibres, construirFechaHora, mensajeSinHorarios, MINUTOS_ANTICIPACION_MINIMA } from '../utilidades/franjas'
import { validarSignosVitales, numeroOpcional, LONGITUD_MAXIMA_MOTIVO } from '../utilidades/validaciones'

const TAMANO_LISTA_MEDICOS = 200
const FORMULARIO_VACIO = {
  medicoId: '',
  fecha: '',
  hora: '',
  pesoKg: '',
  presionSistolica: '',
  presionDiastolica: '',
  contextoSalud: '',
}

export default function AgendarCita() {
  const navigate = useNavigate()
  const [medicos, setMedicos] = useState([])
  const [form, setForm] = useState(FORMULARIO_VACIO)
  const [franjas, setFranjas] = useState([])
  const [cargandoFranjas, setCargandoFranjas] = useState(false)
  const [errors, setErrors] = useState({})
  const [serverError, setServerError] = useState('')
  const [success, setSuccess] = useState(false)
  const [loading, setLoading] = useState(true)
  const [submitting, setSubmitting] = useState(false)

  useEffect(() => {
    Promise.all([
      listarMedicos(0, TAMANO_LISTA_MEDICOS)
        .then((res) => setMedicos((res.contenido || []).filter((m) => m.disponible)))
        .catch(() => setErrors({ medicos: 'No se pudieron cargar los médicos.' })),
      obtenerMiPerfil()
        .catch(() => setServerError('No tiene perfil de paciente. Complete primero sus datos de salud.')),
    ]).finally(() => setLoading(false))
  }, [])

  useEffect(() => {
    if (!form.medicoId || !form.fecha) {
      setFranjas([])
      return undefined
    }
    let activo = true
    setCargandoFranjas(true)
    obtenerDisponibilidad(form.medicoId, form.fecha)
      .then((data) => { if (activo) setFranjas(franjasLibres(data, form.fecha)) })
      .catch(() => { if (activo) setFranjas([]) })
      .finally(() => { if (activo) setCargandoFranjas(false) })
    return () => { activo = false }
  }, [form.medicoId, form.fecha, success])

  const cambiarCampo = (name, value) => {
    setForm((f) => ({
      ...f,
      [name]: value,
      ...(name === 'medicoId' || name === 'fecha' ? { hora: '' } : {}),
    }))
    setErrors((er) => ({ ...er, [name]: '', ...(name === 'medicoId' || name === 'fecha' ? { hora: '' } : {}) }))
  }

  const handleChange = (e) => cambiarCampo(e.target.name, e.target.value)

  const validate = () => {
    const newErrors = validarSignosVitales(form)
    const errorMedico = validarSeleccion(form.medicoId, 'Seleccione un médico')
    const errorHora = validarSeleccion(form.hora, 'Seleccione una hora')
    if (errorMedico) newErrors.medicoId = errorMedico
    if (!form.fecha) newErrors.fecha = 'Seleccione una fecha'
    if (errorHora) newErrors.hora = errorHora
    setErrors(newErrors)
    return Object.keys(newErrors).length === 0
  }

  const handleSubmit = async (e) => {
    e.preventDefault()
    setServerError('')
    setSuccess(false)
    if (!validate()) return

    setSubmitting(true)
    try {
      await crearCita({
        medicoId: Number(form.medicoId),
        fechaHora: construirFechaHora(form.fecha, form.hora),
        pesoKg: numeroOpcional(form.pesoKg),
        presionSistolica: numeroOpcional(form.presionSistolica),
        presionDiastolica: numeroOpcional(form.presionDiastolica),
        contextoSalud: form.contextoSalud.trim() || null,
      })
      setSuccess(true)
      setForm(FORMULARIO_VACIO)
    } catch (err) {
      const datos = err.response?.data
      const porCampo = datos?.detalle ? Object.values(datos.detalle).join(' ') : ''
      setServerError(porCampo || datos?.mensaje || 'No se pudo agendar la cita.')
    } finally {
      setSubmitting(false)
    }
  }

  const medicoElegido = medicos.find((m) => String(m.id) === String(form.medicoId))
  const opcionesMedico = medicos.map((m) => ({ valor: String(m.id), texto: `${m.nombre} — ${m.especialidad || 'Medicina General'}` }))
  const opcionesHora = franjas.map((h) => ({ valor: h, texto: h }))

  const campoNumero = (name, etiqueta, unidad, min, max, inputMode = 'numeric', step = '1') => (
    <CampoTexto id={name} name={name} etiqueta={`${etiqueta} (${unidad})`} opcional type="number" inputMode={inputMode}
                min={min} max={max} step={step} value={form[name]} onChange={handleChange} error={errors[name]} />
  )

  return (
    <Layout title="Agendar cita" subtitle="Elija el médico, la fecha y un horario libre"
            accion={<Boton variante="secundario" icono={ArrowLeft} to="/mis-citas" ancho="movil">Volver a mis citas</Boton>}>
      {loading ? <LoadingSpinner /> : (
        <div className="tarjeta">
          {serverError && <Alerta tipo="error" titulo="No se pudo agendar" className="mb-6">{serverError}</Alerta>}

          {success && (
            <Alerta tipo="exito" titulo="Cita agendada correctamente." className="mb-6">
              <Boton variante="secundario" icono={ClipboardList} to="/mis-citas" className="mt-2">Ver mis citas</Boton>
            </Alerta>
          )}

          <form onSubmit={handleSubmit} noValidate className="space-y-6">
            {errors.medicos && <Alerta tipo="error">{errors.medicos}</Alerta>}

            <div className="space-y-2">
              <CampoSeleccion id="medicoId" name="medicoId" etiqueta="Médico" instruccion="Seleccione un médico"
                              icono={Stethoscope} opciones={opcionesMedico} valor={form.medicoId}
                              onCambio={(v) => cambiarCampo('medicoId', v)} error={errors.medicoId}
                              textoSinOpciones="No hay médicos disponibles en este momento" />
              {medicoElegido && <EtiquetaEspecialidad nombre={medicoElegido.especialidad || 'Medicina General'} />}
            </div>

            <div className="grid grid-cols-1 gap-6 md:grid-cols-2">
              <CampoTexto id="fecha" name="fecha" etiqueta="Fecha" type="date" icono={Calendar}
                          min={fechaLocalISO()} value={form.fecha} onChange={handleChange}
                          disabled={!form.medicoId} error={errors.fecha}
                          ayuda={!form.medicoId ? 'Primero seleccione un médico' : undefined} />

              <CampoSeleccion id="hora" name="hora" etiqueta="Hora" instruccion="Seleccione una hora" icono={Clock}
                              opciones={opcionesHora} valor={form.hora} onCambio={(v) => cambiarCampo('hora', v)}
                              error={errors.hora}
                              deshabilitado={!form.medicoId || !form.fecha}
                              textoDeshabilitado={!form.medicoId ? 'Primero seleccione un médico' : 'Primero seleccione una fecha'}
                              cargando={cargandoFranjas} textoCargando="Consultando horarios…"
                              textoSinOpciones={mensajeSinHorarios(form.fecha)}
                              ayuda={`Solo se muestran horarios con al menos ${MINUTOS_ANTICIPACION_MINIMA} minutos de anticipación.`} />
            </div>

            <fieldset className="space-y-4">
              <legend className="mb-2 text-xl font-bold">Signos vitales y motivo</legend>
              <div className="grid grid-cols-1 gap-4 md:grid-cols-3">
                {campoNumero('pesoKg', 'Peso', 'kg', 1, 400, 'decimal', '0.1')}
                {campoNumero('presionSistolica', 'Presión sistólica', 'mmHg', 50, 300)}
                {campoNumero('presionDiastolica', 'Presión diastólica', 'mmHg', 30, 200)}
              </div>
              <div>
                <CampoTexto id="contextoSalud" name="contextoSalud" etiqueta="Motivo de consulta" opcional como="textarea"
                            rows={3} maxLength={LONGITUD_MAXIMA_MOTIVO} value={form.contextoSalud} onChange={handleChange}
                            placeholder="Escriba brevemente sus síntomas" error={errors.contextoSalud} claseCampo="resize-none" />
                <p className="mt-1 text-right text-sm text-texto-suave">{form.contextoSalud.length}/{LONGITUD_MAXIMA_MOTIVO}</p>
              </div>
            </fieldset>

            <div className="flex flex-col gap-3 pt-2 sm:flex-row">
              <Boton type="submit" icono={CalendarPlus} cargando={submitting} textoCargando="Agendando…" ancho="movil">
                Agendar cita
              </Boton>
              <Boton variante="neutro" icono={X} onClick={() => navigate('/mis-citas')} ancho="movil">
                Cancelar
              </Boton>
            </div>
          </form>
        </div>
      )}
    </Layout>
  )
}
