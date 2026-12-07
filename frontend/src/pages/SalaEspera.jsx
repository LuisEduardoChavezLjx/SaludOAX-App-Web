import { useState, useEffect, useCallback } from 'react'
import { Check, Play, Siren, Users } from 'lucide-react'
import Layout from '../components/Layout'
import InsigniaTriaje from '../components/InsigniaTriaje'
import LeyendaTriaje from '../components/LeyendaTriaje'
import LoadingSpinner from '../components/LoadingSpinner'
import EmptyState from '../components/EmptyState'
import ContenedorDesplazable from '../components/ContenedorDesplazable'
import Boton from '../components/Boton'
import Alerta from '../components/Alerta'
import { obtenerMiPerfil } from '../api/medicoService'
import { listarSalaEspera, iniciarConsulta, finalizarConsulta } from '../api/salaEsperaService'
import { NIVELES_TRIAJE } from '../utilidades/triaje'

const INTERVALO_ACTUALIZACION_MS = 15000

function horaCorta(fecha) {
  return new Date(fecha).toLocaleTimeString('es-MX', { hour: '2-digit', minute: '2-digit' })
}

export default function SalaEspera() {
  const [medicoId, setMedicoId] = useState(null)
  const [turnos, setTurnos] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [accionEnCurso, setAccionEnCurso] = useState(null)
  const [errorAccion, setErrorAccion] = useState(null)

  const cargar = useCallback(async (idMedico) => {
    try {
      setTurnos(await listarSalaEspera(idMedico))
    } catch {
      setError('No se pudo cargar la sala de espera.')
    }
  }, [])

  useEffect(() => {
    let activo = true
    obtenerMiPerfil()
      .then((medico) => {
        if (!activo) return undefined
        setMedicoId(medico.id)
        return cargar(medico.id)
      })
      .catch(() => { if (activo) setError('No se pudo cargar el perfil del médico.') })
      .finally(() => { if (activo) setLoading(false) })
    return () => { activo = false }
  }, [cargar])

  useEffect(() => {
    if (!medicoId) return undefined
    const id = setInterval(() => cargar(medicoId), INTERVALO_ACTUALIZACION_MS)
    return () => clearInterval(id)
  }, [medicoId, cargar])

  const ejecutar = async (citaId, accion, mensajeError) => {
    setAccionEnCurso(citaId)
    setErrorAccion(null)
    try {
      await accion(citaId)
      await cargar(medicoId)
    } catch (err) {
      setErrorAccion(err.response?.data?.mensaje || mensajeError)
    } finally {
      setAccionEnCurso(null)
    }
  }

  if (loading) return <Layout title="Sala de espera"><LoadingSpinner /></Layout>
  if (error) return <Layout title="Sala de espera"><Alerta tipo="error">{error}</Alerta></Layout>

  const todos = turnos || []
  const consultaEnCurso = todos.find((t) => t.estado === 'EN_CONSULTA')
  const pacientesEspera = todos.filter((t) => t.estado === 'ESPERANDO')

  return (
    <Layout title="Sala de espera" subtitle="Se actualiza cada 15 segundos · ordenada por nivel de triaje y llegada">
      <div className="grid grid-cols-1 items-start gap-6 lg:grid-cols-12">
        <div className="min-w-0 space-y-6 lg:col-span-8">
          <section className={`rounded-2xl p-5 ${consultaEnCurso ? 'bg-info text-white' : 'border border-borde bg-superficie'}`} aria-live="polite">
            {consultaEnCurso ? (
              <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
                <div>
                  <p className="text-base font-bold">Consulta en curso</p>
                  <p className="mt-1 text-2xl font-bold">{consultaEnCurso.pacienteNombre}</p>
                </div>
                <Boton variante="neutro" icono={Check} ancho="movil"
                       cargando={accionEnCurso === consultaEnCurso.citaId} textoCargando="Finalizando…"
                       onClick={() => ejecutar(consultaEnCurso.citaId, finalizarConsulta, 'No se pudo finalizar la consulta.')}>
                  Finalizar consulta
                </Boton>
              </div>
            ) : (
              <p className="text-base">No hay ningún paciente en consulta en este momento.</p>
            )}
          </section>

          {errorAccion && <Alerta tipo="error">{errorAccion}</Alerta>}

          <section className="rounded-2xl border border-borde bg-superficie">
            <div className="border-b border-borde px-4 py-4 sm:px-6">
              <h2 className="text-xl font-bold">Fila de hoy</h2>
              <p className="mt-1 text-base text-texto-suave">La espera suma la duración de las consultas que van antes.</p>
            </div>

            {pacientesEspera.length === 0 ? (
              <div className="p-4">
                <EmptyState icon={Users} title="Sin pacientes en espera"
                            description="Los pacientes aparecen aquí cuando se estima su cita al llegar." />
              </div>
            ) : (
              <ContenedorDesplazable etiqueta="Tabla de pacientes en espera" claseInterior="p-3 md:p-0">
                <table className="tabla-responsiva w-full min-w-[40rem] text-left text-base">
                  <thead className="bg-superficie-alterna">
                    <tr>
                      <th scope="col" className="px-4 py-3 font-bold">Lugar</th>
                      <th scope="col" className="px-4 py-3 font-bold">Paciente</th>
                      <th scope="col" className="px-4 py-3 font-bold">Triaje</th>
                      <th scope="col" className="px-4 py-3 font-bold">Espera</th>
                      <th scope="col" className="px-4 py-3 font-bold">Acción</th>
                    </tr>
                  </thead>
                  <tbody>
                    {pacientesEspera.map((p) => {
                      const esPrimero = p.posicion === 1
                      return (
                        <tr key={p.citaId} className="border-t border-borde align-top">
                          <td data-etiqueta="Lugar" className="px-4 py-3 text-2xl font-bold tabular-nums">{p.posicion}</td>
                          <td data-etiqueta="Paciente" className="px-4 py-3">
                            <span className="block font-bold">{p.pacienteNombre}</span>
                            <span className="block text-sm text-texto-suave">Llegó a las {horaCorta(p.horaLlegada)} h</span>
                          </td>
                          <td data-etiqueta="Triaje" className="px-4 py-3"><InsigniaTriaje gravedad={p.gravedad} /></td>
                          <td data-etiqueta="Espera" className="px-4 py-3 font-bold tabular-nums">{p.minutosEsperaEstimados} min</td>
                          <td data-acciones="" className="px-4 py-3">
                            {esPrimero ? (
                              <Boton icono={Play} ancho="movil"
                                     disabled={!!consultaEnCurso}
                                     motivoDeshabilitado="Finalice la consulta en curso para llamar al siguiente paciente."
                                     cargando={accionEnCurso === p.citaId} textoCargando="Iniciando…"
                                     onClick={() => ejecutar(p.citaId, iniciarConsulta, 'No se pudo iniciar la consulta.')}>
                                Iniciar consulta
                              </Boton>
                            ) : (
                              <span className="text-base text-texto-suave">En espera</span>
                            )}
                          </td>
                        </tr>
                      )
                    })}
                  </tbody>
                </table>
              </ContenedorDesplazable>
            )}
          </section>
        </div>

        <aside className="space-y-6 lg:col-span-4">
          <section className="tarjeta">
            <h2 className="text-xl font-bold">Estado de la fila</h2>
            <dl className="mt-4 grid grid-cols-2 gap-3">
              <div className="rounded-xl bg-superficie-alterna px-4 py-3">
                <dt className="text-base font-bold text-texto-suave">En espera</dt>
                <dd className="text-3xl font-bold tabular-nums">{pacientesEspera.length}</dd>
              </div>
              <div className="rounded-xl bg-superficie-alterna px-4 py-3">
                <dt className="text-base font-bold text-texto-suave">Espera del último</dt>
                <dd className="text-3xl font-bold tabular-nums">{pacientesEspera[pacientesEspera.length - 1]?.minutosEsperaEstimados ?? 0} min</dd>
              </div>
            </dl>
          </section>

          <section className="tarjeta">
            <h2 className="text-xl font-bold">Pacientes por nivel</h2>
            <ul className="mt-4 space-y-3">
              {NIVELES_TRIAJE.map((n) => (
                <li key={n.clave} className="flex items-center justify-between gap-3">
                  <InsigniaTriaje gravedad={n.clave} />
                  <span className="text-xl font-bold tabular-nums">{pacientesEspera.filter((p) => p.gravedad === n.clave).length}</span>
                </li>
              ))}
            </ul>
          </section>

          <LeyendaTriaje />

          <Alerta tipo="advertencia" titulo="Urgencias">
            <p className="flex items-start gap-2">
              <Siren className="mt-1 h-5 w-5 shrink-0 text-peligro" aria-hidden="true" />
              Si un paciente presenta una emergencia grave, valore su traslado a urgencias sin esperar turno.
            </p>
          </Alerta>
        </aside>
      </div>
    </Layout>
  )
}
