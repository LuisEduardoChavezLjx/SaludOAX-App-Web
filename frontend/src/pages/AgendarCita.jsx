import { useState, useEffect } from 'react'
import { crearCita } from '../api/citaService'
import { listarMedicos, obtenerDisponibilidad } from '../api/medicoService'
import { obtenerMiPerfil } from '../api/pacienteService'
import Layout from '../components/Layout'
import { useNavigate } from 'react-router-dom'
import { Stethoscope, Calendar, AlertCircle, CheckCircle2, ArrowLeft } from 'lucide-react'
import { fechaLocalISO } from '../utilidades/fechas'
import { franjasLibres, construirFechaHora } from '../utilidades/franjas'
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
        .catch(() => setServerError('No tienes perfil de paciente. Completa tus datos de salud primero.')),
    ]).finally(() => setLoading(false))
  }, [])

  useEffect(() => {
    if (!form.medicoId || !form.fecha) {
      setFranjas([])
      return
    }
    let activo = true
    setCargandoFranjas(true)
    obtenerDisponibilidad(form.medicoId, form.fecha)
      .then((data) => { if (activo) setFranjas(franjasLibres(data, form.fecha)) })
      .catch(() => { if (activo) setFranjas([]) })
      .finally(() => { if (activo) setCargandoFranjas(false) })
    return () => { activo = false }
  }, [form.medicoId, form.fecha, success])

  const handleChange = (e) => {
    const { name, value } = e.target
    setForm((f) => ({
      ...f,
      [name]: value,
      ...(name === 'medicoId' || name === 'fecha' ? { hora: '' } : {}),
    }))
    if (errors[name]) setErrors((er) => ({ ...er, [name]: '' }))
  }

  const validate = () => {
    const newErrors = validarSignosVitales(form)
    if (!form.medicoId) newErrors.medicoId = 'Selecciona un médico'
    if (!form.fecha) newErrors.fecha = 'Selecciona una fecha'
    if (!form.hora) newErrors.hora = 'Selecciona un horario disponible'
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

  const campoNumero = (name, etiqueta, unidad, min, max, step = '1') => (
    <div>
      <label htmlFor={name} className="label">{etiqueta} <span className="text-muted font-normal">({unidad}, opcional)</span></label>
      <input id={name} name={name} type="number" inputMode="decimal" min={min} max={max} step={step}
             value={form[name]} onChange={handleChange} className="input-field" />
      {errors[name] && <p className="mt-1.5 text-xs font-semibold text-urgente">{errors[name]}</p>}
    </div>
  )

  return (
    <Layout title="Agendar cita" subtitle="Selecciona el médico, la fecha y un horario libre">
      <button
        onClick={() => navigate('/mis-citas')}
        className="mb-6 inline-flex items-center gap-2 text-sm font-semibold text-muted hover:text-ink transition-colors duration-150"
      >
        <ArrowLeft className="w-4 h-4" />
        Volver a mis citas
      </button>

      <div className="card">
        {loading && (
          <div className="text-center py-8">
            <p className="text-muted">Cargando...</p>
          </div>
        )}

        {serverError && !loading && (
          <div className="mb-6 flex items-center gap-3 rounded-xl border border-urgente/30 bg-urgente/5 px-4 py-3 text-sm text-urgente" role="alert">
            <AlertCircle className="w-5 h-5 shrink-0" />
            {serverError}
          </div>
        )}

        {success && (
          <div className="mb-6 flex items-center gap-3 rounded-xl border border-leve/30 bg-leve/5 px-4 py-3 text-sm text-leve" role="status">
            <CheckCircle2 className="w-5 h-5 shrink-0" />
            Cita agendada correctamente.
          </div>
        )}

        {!loading && (
          <form onSubmit={handleSubmit} noValidate className="space-y-6">
            {errors.medicos && <p className="text-xs font-semibold text-urgente">{errors.medicos}</p>}
            <div>
              <label htmlFor="medicoId" className="label">Médico</label>
              <div className="relative">
                <Stethoscope className="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-muted pointer-events-none" />
                <select id="medicoId" name="medicoId" value={form.medicoId} onChange={handleChange}
                        className="input-field pl-10 appearance-none bg-white" required>
                  <option value="">-- Selecciona un médico --</option>
                  {medicos.map((m) => (
                    <option key={m.id} value={m.id}>
                      {m.nombre} ({m.especialidad || 'Medicina General'})
                    </option>
                  ))}
                </select>
              </div>
              {errors.medicoId && <p className="mt-1.5 text-xs font-semibold text-urgente">{errors.medicoId}</p>}
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-6">
              <div>
                <label htmlFor="fecha" className="label">Fecha</label>
                <div className="relative">
                  <Calendar className="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-muted pointer-events-none" />
                  <input id="fecha" name="fecha" type="date" min={fechaLocalISO()} value={form.fecha}
                         onChange={handleChange} disabled={!form.medicoId} className="input-field pl-10" required />
                </div>
                {errors.fecha && <p className="mt-1.5 text-xs font-semibold text-urgente">{errors.fecha}</p>}
              </div>

              <div>
                <label htmlFor="hora" className="label">Hora</label>
                <select id="hora" name="hora" value={form.hora} onChange={handleChange}
                        disabled={!form.fecha || cargandoFranjas || franjas.length === 0}
                        className="input-field appearance-none bg-white" required>
                  <option value="">
                    {!form.fecha
                      ? 'Selecciona primero una fecha'
                      : cargandoFranjas
                        ? 'Consultando disponibilidad...'
                        : franjas.length ? '-- Selecciona un horario libre --' : 'Sin horarios libres ese día'}
                  </option>
                  {franjas.map((s) => (
                    <option key={s} value={s}>{s}</option>
                  ))}
                </select>
                {errors.hora && <p className="mt-1.5 text-xs font-semibold text-urgente">{errors.hora}</p>}
              </div>
            </div>

            <fieldset className="space-y-4">
              <legend className="text-sm font-semibold uppercase tracking-[0.06em] text-muted mb-2">Signos vitales y motivo</legend>
              <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
                {campoNumero('pesoKg', 'Peso', 'kg', 1, 400, '0.1')}
                {campoNumero('presionSistolica', 'Presión sistólica', 'mmHg', 50, 300)}
                {campoNumero('presionDiastolica', 'Presión diastólica', 'mmHg', 30, 200)}
              </div>
              <div>
                <label htmlFor="contextoSalud" className="label">Motivo de consulta <span className="text-muted font-normal">(opcional)</span></label>
                <textarea id="contextoSalud" name="contextoSalud" rows={3} maxLength={LONGITUD_MAXIMA_MOTIVO}
                          value={form.contextoSalud} onChange={handleChange} className="input-field resize-none"
                          placeholder="Describe brevemente tus síntomas" />
                <div className="mt-1.5 flex items-center justify-between">
                  {errors.contextoSalud && <p className="text-xs font-semibold text-urgente">{errors.contextoSalud}</p>}
                  <p className="text-xs text-muted/60 ml-auto">{form.contextoSalud.length}/{LONGITUD_MAXIMA_MOTIVO}</p>
                </div>
              </div>
            </fieldset>

            <div className="flex flex-col sm:flex-row sm:items-center gap-3 pt-2">
              <button type="submit" disabled={submitting} className="btn-primary sm:w-auto sm:px-6 inline-flex items-center justify-center gap-2">
                {submitting ? 'Agendando...' : 'Agendar cita'}
              </button>
              <button type="button" onClick={() => navigate('/mis-citas')} className="btn-secondary">
                Cancelar
              </button>
            </div>
          </form>
        )}
      </div>
    </Layout>
  )
}
