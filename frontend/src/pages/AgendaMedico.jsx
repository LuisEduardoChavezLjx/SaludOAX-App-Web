import { useState, useEffect, useCallback } from 'react'
import Layout from '../components/Layout'
import InsigniaTriaje from '../components/InsigniaTriaje'
import LeyendaTriaje from '../components/LeyendaTriaje'
import EstadoCitaBadge from '../components/EstadoCitaBadge'
import Pagination from '../components/Pagination'
import LoadingSpinner from '../components/LoadingSpinner'
import EmptyState from '../components/EmptyState'
import { Search, Zap, LoaderCircle, CheckCircle2 } from 'lucide-react'
import { listarCitasPorMedico, cambiarEstadoCita } from '../api/citaService'
import { estimarCita, confirmarEstimacion } from '../api/estimacionService'
import { obtenerMiPerfil } from '../api/medicoService'
import { fechaLocalISO, formatoFechaLarga } from '../utilidades/fechas'
import { etiquetaOrigen } from '../utilidades/franjas'
import { OPCIONES_TRIAJE, nivelTriaje } from '../utilidades/triaje'
import CampoSeleccion, { validarSeleccion } from '../components/CampoSeleccion'

const ESTILO_ETIQUETA = 'block text-[11px] font-semibold uppercase tracking-[0.06em] text-muted mb-1.5'

function OrigenEtiqueta({ cita }) {
  const etiqueta = etiquetaOrigen(cita)
  if (!etiqueta) return null
  const color = cita.confirmada ? 'bg-leve/10 text-leve border-leve/30' : 'bg-subtle text-muted border-line'
  return (
    <span className={`inline-flex items-center gap-1 rounded-full border px-2 py-0.5 text-[11px] font-semibold ${color}`}>
      {cita.confirmada && <CheckCircle2 className="w-3 h-3" />}
      {etiqueta}
    </span>
  )
}

export default function AgendaMedico() {
  const [citas, setCitas] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const [seleccionadaId, setSeleccionadaId] = useState(null)
  const [buscador, setBuscador] = useState('')
  const [filtroEstado, setFiltroEstado] = useState('TODOS')
  const [filtroFecha, setFiltroFecha] = useState(fechaLocalISO())
  const [page, setPage] = useState(0)
  const [procesando, setProcesando] = useState(null)
  const [mensajeAccion, setMensajeAccion] = useState(null)
  const [correccion, setCorreccion] = useState({ gravedad: '', minutos: '' })

  useEffect(() => {
    let activo = true
    setLoading(true)
    setError(null)
    obtenerMiPerfil()
      .then((medico) => listarCitasPorMedico(medico.id, page))
      .then((data) => {
        if (activo) setCitas(data)
      })
      .catch(() => {
        if (activo) setError('No se pudo cargar la agenda del día.')
      })
      .finally(() => {
        if (activo) setLoading(false)
      })
    return () => { activo = false }
  }, [page])

  const seleccionada = citas?.contenido?.find((c) => c.id === seleccionadaId) || null

  const actualizarCita = useCallback((id, cambios) => {
    setCitas((prev) => prev && {
      ...prev,
      contenido: prev.contenido.map((c) => (c.id === id ? { ...c, ...cambios } : c)),
    })
  }, [])

  const handleSelect = useCallback((cita) => {
    setSeleccionadaId(cita.id)
    setMensajeAccion(null)
    setCorreccion({
      gravedad: cita.gravedad || '',
      minutos: cita.tiempoEstimadoMin ? String(cita.tiempoEstimadoMin) : '',
    })
  }, [])

  const ejecutar = async (clave, accion, exito) => {
    setProcesando(clave)
    setMensajeAccion(null)
    try {
      await accion()
      setMensajeAccion({ tipo: 'exito', texto: exito })
    } catch (err) {
      setMensajeAccion({ tipo: 'error', texto: err.response?.data?.mensaje || 'No se pudo completar la acción.' })
    } finally {
      setProcesando(null)
    }
  }

  const handleEstimar = () => ejecutar('estimar', async () => {
    const res = await estimarCita(seleccionada.id)
    actualizarCita(seleccionada.id, {
      gravedad: res.gravedad,
      tiempoEstimadoMin: res.tiempoEstimadoMin,
      gravedadSugerida: res.gravedadSugerida,
      tiempoSugeridoMin: res.tiempoSugeridoMin,
      origen: res.origen,
      confirmada: res.confirmada,
    })
    setCorreccion({ gravedad: res.gravedad, minutos: String(res.tiempoEstimadoMin) })
  }, 'Estimación calculada. Confírmela o corríjala antes de atender.')

  const minutosValidos = Number.isInteger(Number(correccion.minutos))
    && Number(correccion.minutos) >= 1 && Number(correccion.minutos) <= 240

  const handleConfirmarEstimacion = (e) => {
    e.preventDefault()
    if (!minutosValidos || !correccion.gravedad) return
    ejecutar('confirmar', async () => {
      const res = await confirmarEstimacion(seleccionada.id, correccion.gravedad, Number(correccion.minutos))
      actualizarCita(seleccionada.id, {
        gravedad: res.gravedad,
        tiempoEstimadoMin: res.tiempoEstimadoMin,
        confirmada: res.confirmada,
      })
    }, 'Estimación confirmada.')
  }

  const handleConfirmarCita = () => ejecutar('cita', async () => {
    const res = await cambiarEstadoCita(seleccionada.id, 'CONFIRMADA')
    actualizarCita(seleccionada.id, { estado: res.estado })
  }, 'Cita confirmada.')

  if (loading) return <Layout title="Agenda del día"><LoadingSpinner /></Layout>
  if (error) return <Layout title="Agenda del día"><EmptyState title="Error" description={error} /></Layout>

  const hayCitasEnOtraFecha = !!filtroFecha && (citas?.contenido?.length ?? 0) > 0
  const citasFiltradas = (citas?.contenido || []).filter((cita) => {
    const coincideNombre = cita.pacienteNombre.toLowerCase().includes(buscador.toLowerCase())
    const coincideEstado = filtroEstado === 'TODOS' || cita.estado === filtroEstado
    const coincideFecha = !filtroFecha || cita.fechaHora.startsWith(filtroFecha)
    return coincideNombre && coincideEstado && coincideFecha
  })
  const activa = seleccionada && (seleccionada.estado === 'PENDIENTE' || seleccionada.estado === 'CONFIRMADA')

  return (
      <Layout title="Agenda del día" subtitle={new Date().toLocaleDateString('es-MX', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' })}>
        <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
          <section className="lg:col-span-8 rounded-xl border border-line bg-white min-w-0">
            <div className="px-4 sm:px-6 py-4 border-b border-line flex flex-wrap items-end gap-4">
              <div className="min-w-[200px] flex-1">
                <label htmlFor="buscar" className="block text-xs font-semibold uppercase tracking-[0.06em] text-muted mb-2">Buscar paciente</label>
                <div className="relative">
                  <span className="absolute inset-y-0 left-0 pl-3 flex items-center text-muted pointer-events-none">
                    <Search className="w-5 h-5" />
                  </span>
                  <input id="buscar" type="search" placeholder="Nombre del paciente" value={buscador} onChange={(e) => setBuscador(e.target.value)}
                         className="w-full rounded-lg border border-line bg-white pl-10 pr-3 py-2 text-sm text-ink placeholder:text-slate-400 focus:border-brand-700 focus:ring-2 focus:ring-brand-700/25 focus:outline-none" />
                </div>
              </div>
              <div className="min-w-[150px]">
                <label htmlFor="filtro-estado" className="block text-xs font-semibold uppercase tracking-[0.06em] text-muted mb-2">Estado</label>
                <select id="filtro-estado" value={filtroEstado} onChange={(e) => setFiltroEstado(e.target.value)}
                        className="w-full rounded-lg border border-line bg-white px-3 py-2 text-sm text-ink focus:border-brand-700 focus:ring-2 focus:ring-brand-700/25 focus:outline-none">
                  <option value="TODOS">Todos</option>
                  <option value="PENDIENTE">Pendiente</option>
                  <option value="CONFIRMADA">Confirmada</option>
                  <option value="ATENDIDA">Atendida</option>
                  <option value="CANCELADA">Cancelada</option>
                </select>
              </div>
              <div className="min-w-[150px]">
                <label htmlFor="filtro-fecha" className="block text-xs font-semibold uppercase tracking-[0.06em] text-muted mb-2">Fecha</label>
                <input id="filtro-fecha" type="date" value={filtroFecha} onChange={(e) => setFiltroFecha(e.target.value)}
                       className="w-full rounded-lg border border-line bg-white px-3 py-2 text-sm text-ink focus:border-brand-700 focus:ring-2 focus:ring-brand-700/25 focus:outline-none" />
              </div>
            </div>

            {citasFiltradas.length === 0 ? (
                <EmptyState
                    title={filtroFecha ? `Sin citas el ${formatoFechaLarga(filtroFecha)}` : 'Sin citas'}
                    description={
                      hayCitasEnOtraFecha
                          ? `Esta página tiene ${citas.contenido.length} cita(s) en otras fechas.`
                          : 'No hay citas que coincidan con los filtros.'
                    }
                >
                  {hayCitasEnOtraFecha && (
                      <button type="button" onClick={() => setFiltroFecha('')}
                              className="text-sm font-semibold text-brand-700 hover:text-brand-800 underline underline-offset-4">
                        Ver todas las fechas
                      </button>
                  )}
                </EmptyState>
            ) : (
                <>
                  <div className="overflow-x-auto">
                    <table className="w-full text-sm">
                      <thead>
                      <tr className="bg-subtle text-left">
                        <th scope="col" className="px-4 sm:px-6 py-3 text-xs font-semibold uppercase tracking-[0.06em] text-muted">Hora</th>
                        <th scope="col" className="px-4 sm:px-6 py-3 text-xs font-semibold uppercase tracking-[0.06em] text-muted">Paciente</th>
                        <th scope="col" className="px-4 sm:px-6 py-3 text-xs font-semibold uppercase tracking-[0.06em] text-muted">Gravedad</th>
                        <th scope="col" className="px-4 sm:px-6 py-3 text-xs font-semibold uppercase tracking-[0.06em] text-muted text-right">Duración</th>
                        <th scope="col" className="px-4 sm:px-6 py-3 text-xs font-semibold uppercase tracking-[0.06em] text-muted">Estado</th>
                      </tr>
                      </thead>
                      <tbody>
                      {citasFiltradas.map((cita) => (
                          <tr key={cita.id} onClick={() => handleSelect(cita)}
                              className={`border-t border-line cursor-pointer transition-colors duration-150 ${
                                  seleccionadaId === cita.id ? 'bg-brand-50' : 'hover:bg-subtle/60'
                              }`}>
                            <td className="px-4 sm:px-6 py-4 font-semibold tabular-nums whitespace-nowrap">
                              {new Date(cita.fechaHora).toLocaleTimeString('es-MX', { hour: '2-digit', minute: '2-digit' })}
                            </td>
                            <td className="px-4 sm:px-6 py-4">
                              <span className="block font-medium">{cita.pacienteNombre}</span>
                              <span className="block text-xs text-muted">{cita.contextoSalud || 'Sin motivo registrado'}</span>
                            </td>
                            <td className="px-4 sm:px-6 py-4">
                              <div className="flex flex-col items-start gap-1">
                                <InsigniaTriaje gravedad={cita.gravedad} />
                                <OrigenEtiqueta cita={cita} />
                              </div>
                            </td>
                            <td className="px-4 sm:px-6 py-4 text-right tabular-nums">{cita.tiempoEstimadoMin ? `${cita.tiempoEstimadoMin} min` : '—'}</td>
                            <td className="px-4 sm:px-6 py-4"><EstadoCitaBadge estado={cita.estado} /></td>
                          </tr>
                      ))}
                      </tbody>
                    </table>
                  </div>
                  <Pagination page={citas.paginaActual} totalPages={citas.totalPaginas} totalElements={citas.totalElementos} size={citas.tamanoPagina} onPageChange={setPage} />
                </>
            )}
          </section>

          <aside className="lg:col-span-4 rounded-xl border border-line bg-white">
            {!seleccionada ? (
                <div className="p-6 text-center text-sm text-muted">
                  <p>Seleccione una cita de la lista para ver su detalle.</p>
                </div>
            ) : (
                <>
                  <div className="px-6 py-5 border-b border-line">
                    <p className="text-xs font-semibold uppercase tracking-[0.08em] text-muted">
                      Cita seleccionada · {new Date(seleccionada.fechaHora).toLocaleTimeString('es-MX', { hour: '2-digit', minute: '2-digit' })} h
                    </p>
                    <h2 className="mt-2 text-xl font-semibold tracking-[-0.02em]">{seleccionada.pacienteNombre}</h2>
                    <div className="mt-2 flex items-center gap-2">
                      <EstadoCitaBadge estado={seleccionada.estado} />
                      <span className="text-sm text-muted">Cita #{seleccionada.id}</span>
                    </div>
                    {seleccionada.estado === 'PENDIENTE' && (
                        <button type="button" onClick={handleConfirmarCita} disabled={!!procesando}
                                className="mt-4 btn-secondary w-full">
                          {procesando === 'cita' ? 'Confirmando...' : 'Confirmar cita'}
                        </button>
                    )}
                  </div>

                  {mensajeAccion && (
                      <p role={mensajeAccion.tipo === 'error' ? 'alert' : 'status'}
                         className={`px-6 pt-4 text-xs font-semibold ${mensajeAccion.tipo === 'error' ? 'text-urgente' : 'text-leve'}`}>
                        {mensajeAccion.texto}
                      </p>
                  )}

                  <div className="px-6 py-5 border-b border-line">
                    <h3 className="text-sm font-semibold">Motivo de consulta</h3>
                    <p className="mt-2 text-sm text-muted leading-6">{seleccionada.contextoSalud || 'Sin notas registradas.'}</p>
                  </div>

                  <div className="px-6 py-5 border-b border-line">
                    <h3 className="text-sm font-semibold">Signos vitales de esta visita</h3>
                    <div className="mt-4 grid grid-cols-3 gap-3">
                      <div>
                        <span className={ESTILO_ETIQUETA}>Peso (kg)</span>
                        <p className="text-sm font-semibold tabular-nums">{seleccionada.pesoKg ?? '—'}</p>
                      </div>
                      <div>
                        <span className={ESTILO_ETIQUETA}>Sistólica</span>
                        <p className="text-sm font-semibold tabular-nums">{seleccionada.presionSistolica ?? '—'}</p>
                      </div>
                      <div>
                        <span className={ESTILO_ETIQUETA}>Diastólica</span>
                        <p className="text-sm font-semibold tabular-nums">{seleccionada.presionDiastolica ?? '—'}</p>
                      </div>
                    </div>

                    {activa && (
                        <div className="mt-4">
                          <button type="button" onClick={handleEstimar} disabled={!!procesando}
                                  className="flex items-center gap-2 rounded-lg bg-brand-700 px-4 py-2 text-sm font-semibold text-white transition-colors duration-150 hover:bg-brand-800 active:bg-brand-900 focus:outline-none focus:ring-2 focus:ring-brand-600 focus:ring-offset-2 disabled:opacity-50">
                            {procesando === 'estimar' ? <LoaderCircle className="w-5 h-5 animate-spin" /> : <Zap className="w-5 h-5" />}
                            {procesando === 'estimar' ? 'Estimando...' : (seleccionada.gravedad ? 'Recalcular estimación' : 'Estimar con IA')}
                          </button>
                        </div>
                    )}
                  </div>

                  {seleccionada.gravedad && (
                      <div className="px-6 py-5 border-b border-line">
                        <div className="flex items-center justify-between gap-2">
                          <h3 className="text-sm font-semibold">Estimación de consulta</h3>
                          <OrigenEtiqueta cita={seleccionada} />
                        </div>
                        <div className="mt-4 grid grid-cols-2 gap-3">
                          <div className="rounded-lg bg-subtle px-4 py-3">
                            <p className="text-[11px] font-semibold uppercase tracking-[0.06em] text-muted">Gravedad final</p>
                            <p className="mt-2"><InsigniaTriaje gravedad={seleccionada.gravedad} /></p>
                          </div>
                          <div className="rounded-lg bg-subtle px-4 py-3">
                            <p className="text-[11px] font-semibold uppercase tracking-[0.06em] text-muted">Duración final</p>
                            <p className="mt-1.5 flex items-baseline gap-1.5">
                              <span className="text-2xl font-semibold tabular-nums tracking-[-0.02em]">{seleccionada.tiempoEstimadoMin}</span>
                              <span className="text-sm text-muted font-medium">min</span>
                            </p>
                          </div>
                        </div>
                        {seleccionada.gravedadSugerida && (
                            <p className="mt-3 text-xs text-muted">
                              Sugerido por el sistema ({seleccionada.origen === 'IA' ? 'IA' : 'respaldo determinista'}): {nivelTriaje(seleccionada.gravedadSugerida)?.etiqueta.toLowerCase() || seleccionada.gravedadSugerida}, {seleccionada.tiempoSugeridoMin} min.
                            </p>
                        )}
                      </div>
                  )}

                  {seleccionada.gravedad && activa && (
                      <form onSubmit={handleConfirmarEstimacion} className="px-6 py-5" noValidate>
                        <h3 className="text-sm font-semibold">Confirmar o corregir estimación</h3>
                        <div className="mt-4 grid grid-cols-2 gap-3">
                          <CampoSeleccion id="correccion-gravedad" etiqueta="Nivel de triaje" instruccion="Seleccione un nivel de triaje"
                                          opciones={OPCIONES_TRIAJE} valor={correccion.gravedad}
                                          error={validarSeleccion(correccion.gravedad, 'Seleccione un nivel de triaje')}
                                          onCambio={(v) => setCorreccion((c) => ({ ...c, gravedad: v, minutos: String(nivelTriaje(v)?.duracionMin ?? c.minutos) }))} />
                          <div>
                            <label htmlFor="correccion-minutos" className={ESTILO_ETIQUETA}>Minutos (1–240)</label>
                            <input id="correccion-minutos" type="number" min={1} max={240} step={1} value={correccion.minutos}
                                   onChange={(e) => setCorreccion((c) => ({ ...c, minutos: e.target.value }))}
                                   className="w-full rounded-lg border border-line bg-white px-3 py-2 text-sm tabular-nums" />
                          </div>
                        </div>
                        {!minutosValidos && <p className="mt-2 text-xs font-semibold text-urgente">Indique un número entero de minutos entre 1 y 240.</p>}
                        <button type="submit" disabled={!!procesando || !minutosValidos}
                                className="mt-4 w-full rounded-lg bg-leve px-4 py-2 text-sm font-semibold text-white hover:opacity-90 disabled:opacity-50">
                          {procesando === 'confirmar' ? 'Guardando...' : 'Confirmar estimación'}
                        </button>
                        <p className="mt-3 text-xs text-muted">La gravedad y los minutos confirmados ordenan la sala de espera. Es una referencia operativa, no un diagnóstico.</p>
                      </form>
                  )}
                </>
            )}
          </aside>
        </div>
      </Layout>
  )
}
