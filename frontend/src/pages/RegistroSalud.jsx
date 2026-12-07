import { useState, useEffect } from 'react'
import { Calendar, FileText, Heart, Phone, Save, Stethoscope, User } from 'lucide-react'
import { crearPerfilPaciente, obtenerMiPerfil, actualizarPerfilPaciente, obtenerUltimosVitales } from '../api/pacienteService'
import { useAuth } from '../context/AuthContext'
import Layout from '../components/Layout'
import Boton from '../components/Boton'
import Alerta from '../components/Alerta'
import CampoTexto from '../components/CampoTexto'
import CampoSeleccion from '../components/CampoSeleccion'
import LoadingSpinner from '../components/LoadingSpinner'
import { fechaLocalISO } from '../utilidades/fechas'

const OPCIONES_SEXO = [
  { valor: 'FEMENINO', texto: 'Femenino' },
  { valor: 'MASCULINO', texto: 'Masculino' },
  { valor: 'OTRO', texto: 'Otro' },
]

function guardarNombreLocal(nombre) {
  try {
    const guardado = JSON.parse(localStorage.getItem('saludoax_user') || '{}')
    guardado.nombre = nombre
    localStorage.setItem('saludoax_user', JSON.stringify(guardado))
  } catch {
    return
  }
}

export default function RegistroSalud() {
  const { updateUser } = useAuth()
  const [form, setForm] = useState({
    nombre: '',
    telefono: '',
    fechaNacimiento: '',
    sexo: '',
    contextoSalud: '',
  })
  const [ultimosVitales, setUltimosVitales] = useState(null)
  const [errors, setErrors] = useState({})
  const [serverError, setServerError] = useState('')
  const [success, setSuccess] = useState(false)
  const [loading, setLoading] = useState(true)
  const [submitting, setSubmitting] = useState(false)
  const [editando, setEditando] = useState(false)
  const [perfilId, setPerfilId] = useState(null)
  const [vitalesPerfil, setVitalesPerfil] = useState({ pesoKg: null, presionSistolica: null, presionDiastolica: null })

  useEffect(() => {
    Promise.all([
      obtenerMiPerfil()
        .then((perfil) => {
          setEditando(true)
          setPerfilId(perfil.id)
          setVitalesPerfil({
            pesoKg: perfil.pesoKg ?? null,
            presionSistolica: perfil.presionSistolica ?? null,
            presionDiastolica: perfil.presionDiastolica ?? null,
          })
          setForm({
            nombre: perfil.nombre || '',
            telefono: perfil.telefono || '',
            fechaNacimiento: perfil.fechaNacimiento || '',
            sexo: perfil.sexo || '',
            contextoSalud: perfil.contextoSalud || '',
          })
        })
        .catch(() => setEditando(false)),
      obtenerUltimosVitales()
        .then(setUltimosVitales)
        .catch(() => setUltimosVitales(null)),
    ]).finally(() => setLoading(false))
  }, [])

  const cambiar = (name, value) => {
    setForm((f) => ({ ...f, [name]: value }))
    setErrors((er) => ({ ...er, [name]: '' }))
  }

  const validate = () => {
    const newErrors = {}
    if (!form.nombre.trim()) newErrors.nombre = 'Escriba su nombre completo.'
    if (form.contextoSalud.length > 500) newErrors.contextoSalud = 'Máximo 500 caracteres.'
    if (form.telefono && !/^[0-9 +()-]{7,20}$/.test(form.telefono)) newErrors.telefono = 'Escriba un teléfono válido, solo números.'
    if (form.fechaNacimiento && form.fechaNacimiento >= fechaLocalISO()) {
      newErrors.fechaNacimiento = 'La fecha de nacimiento debe ser anterior a hoy.'
    }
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
      const payload = {
        nombre: form.nombre,
        telefono: form.telefono || null,
        fechaNacimiento: form.fechaNacimiento || null,
        sexo: form.sexo || null,
        pesoKg: vitalesPerfil.pesoKg,
        presionSistolica: vitalesPerfil.presionSistolica,
        presionDiastolica: vitalesPerfil.presionDiastolica,
        contextoSalud: form.contextoSalud,
      }
      if (editando && perfilId) {
        await actualizarPerfilPaciente(perfilId, payload)
      } else {
        const creado = await crearPerfilPaciente(payload)
        setEditando(true)
        setPerfilId(creado?.id ?? null)
      }
      guardarNombreLocal(payload.nombre)
      updateUser({ nombre: payload.nombre })
      setSuccess(true)
    } catch (err) {
      setServerError(err.response?.data?.mensaje || 'No se pudo guardar la información.')
    } finally {
      setSubmitting(false)
    }
  }

  const vitalesDisponibles = ultimosVitales && ultimosVitales.pesoKg != null

  return (
    <Layout title={editando ? 'Mis datos de salud' : 'Datos de salud'} subtitle="Información que ayuda a estimar su consulta">
      {loading ? <LoadingSpinner /> : (
        <form onSubmit={handleSubmit} noValidate className="space-y-6">
          {serverError && <Alerta tipo="error" titulo="No se pudo guardar">{serverError}</Alerta>}
          {success && <Alerta tipo="exito" titulo="Información guardada correctamente." />}

          <section className="tarjeta space-y-5">
            <h2 className="flex items-center gap-2 text-xl font-bold">
              <User className="h-6 w-6 text-texto-suave" aria-hidden="true" />
              Datos personales
            </h2>
            <div className="grid grid-cols-1 gap-5 md:grid-cols-2">
              <CampoTexto id="nombre" name="nombre" etiqueta="Nombre completo" autoComplete="name" className="md:col-span-2"
                          value={form.nombre} onChange={(e) => cambiar('nombre', e.target.value)} error={errors.nombre} />
              <CampoTexto id="telefono" name="telefono" etiqueta="Teléfono" opcional type="tel" inputMode="tel" autoComplete="tel"
                          icono={Phone} value={form.telefono} onChange={(e) => cambiar('telefono', e.target.value)} error={errors.telefono} />
              <CampoTexto id="fechaNacimiento" name="fechaNacimiento" etiqueta="Fecha de nacimiento" opcional type="date"
                          autoComplete="bday" icono={Calendar} max={fechaLocalISO()} value={form.fechaNacimiento}
                          onChange={(e) => cambiar('fechaNacimiento', e.target.value)} error={errors.fechaNacimiento} />
              <CampoSeleccion id="sexo" name="sexo" etiqueta="Sexo" instruccion="Seleccione una opción"
                              opciones={OPCIONES_SEXO} valor={form.sexo} onCambio={(v) => cambiar('sexo', v)} />
            </div>
          </section>

          <section className="tarjeta">
            <h2 className="flex items-center gap-2 text-xl font-bold">
              <Heart className="h-6 w-6 text-texto-suave" aria-hidden="true" />
              Signos vitales de su última consulta
            </h2>
            {!vitalesDisponibles ? (
              <p className="mt-4 rounded-xl border-2 border-dashed border-borde bg-superficie-alterna px-4 py-6 text-center text-base">
                Aún no hay registros. Se capturan durante su consulta.
              </p>
            ) : (
              <div className="mt-4 space-y-3">
                <p className="flex items-center gap-2 text-base">
                  <Calendar className="h-5 w-5 shrink-0 text-texto-suave" aria-hidden="true" />
                  Registrados el {new Date(ultimosVitales.fechaCita).toLocaleDateString('es-MX', {
                    weekday: 'long', day: 'numeric', month: 'long', year: 'numeric', hour: '2-digit', minute: '2-digit',
                  })}
                </p>
                {ultimosVitales.medicoNombre && (
                  <p className="flex items-center gap-2 text-base">
                    <Stethoscope className="h-5 w-5 shrink-0 text-texto-suave" aria-hidden="true" />
                    Le atendió <span className="font-bold">{ultimosVitales.medicoNombre}</span>
                  </p>
                )}
                <dl className="grid grid-cols-1 gap-3 sm:grid-cols-3">
                  <div className="rounded-xl bg-superficie-alterna px-4 py-3">
                    <dt className="text-base font-bold text-texto-suave">Peso</dt>
                    <dd className="text-2xl font-bold tabular-nums">{ultimosVitales.pesoKg} kg</dd>
                  </div>
                  <div className="rounded-xl bg-superficie-alterna px-4 py-3">
                    <dt className="text-base font-bold text-texto-suave">Presión sistólica</dt>
                    <dd className="text-2xl font-bold tabular-nums">{ultimosVitales.presionSistolica} mmHg</dd>
                  </div>
                  <div className="rounded-xl bg-superficie-alterna px-4 py-3">
                    <dt className="text-base font-bold text-texto-suave">Presión diastólica</dt>
                    <dd className="text-2xl font-bold tabular-nums">{ultimosVitales.presionDiastolica} mmHg</dd>
                  </div>
                </dl>
              </div>
            )}
          </section>

          <section className="tarjeta">
            <h2 className="flex items-center gap-2 text-xl font-bold">
              <FileText className="h-6 w-6 text-texto-suave" aria-hidden="true" />
              Antecedentes y notas
            </h2>
            <div className="mt-4">
              <CampoTexto id="contextoSalud" name="contextoSalud" etiqueta="Enfermedades, alergias o notas" opcional
                          como="textarea" rows={4} maxLength={500} claseCampo="resize-none"
                          value={form.contextoSalud} onChange={(e) => cambiar('contextoSalud', e.target.value)}
                          placeholder="Por ejemplo: diabetes, alergia a la penicilina" error={errors.contextoSalud} />
              <p className="mt-1 text-right text-sm text-texto-suave">{form.contextoSalud.length}/500</p>
            </div>
          </section>

          <Boton type="submit" icono={Save} cargando={submitting} textoCargando="Guardando…" ancho="movil">
            Guardar datos
          </Boton>
        </form>
      )}
    </Layout>
  )
}
