import { useState, useEffect, useCallback, useRef } from 'react'
import { Calendar, CalendarCheck, CheckCircle2, Eye, Search, Save, Zap } from 'lucide-react'
import Layout from '../components/Layout'
import InsigniaTriaje from '../components/InsigniaTriaje'
import LeyendaTriaje from '../components/LeyendaTriaje'
import EstadoCitaBadge, { OPCIONES_ESTADO_CITA } from '../components/EstadoCitaBadge'
import Pagination from '../components/Pagination'
import LoadingSpinner from '../components/LoadingSpinner'
import EmptyState from '../components/EmptyState'
import ContenedorDesplazable from '../components/ContenedorDesplazable'
import Boton from '../components/Boton'
import Alerta from '../components/Alerta'
import CampoTexto from '../components/CampoTexto'
import CampoSeleccion, { validarSeleccion } from '../components/CampoSeleccion'
import { listarCitasPorMedico, cambiarEstadoCita } from '../api/citaService'
import { estimarCita, confirmarEstimacion } from '../api/estimacionService'
import { obtenerMiPerfil } from '../api/medicoService'
import { fechaLocalISO, formatoFechaLarga } from '../utilidades/fechas'
import { etiquetaOrigen } from '../utilidades/franjas'
import { OPCIONES_TRIAJE, nivelTriaje } from '../utilidades/triaje'

const OPCIONES_FILTRO_ESTADO = [{ valor: 'TODOS', texto: 'Todos los estados' }, ...OPCIONES_ESTADO_CITA]

function horaCorta(fechaHora) {
  return new Date(fechaHora).toLocaleTimeString('es-MX', { hour: '2-digit', minute: '2-digit' })
}

function OrigenEtiqueta({ cita }) {
  const etiqueta = etiquetaOrigen(cita)
  if (!etiqueta) return null
  const clases = cita.confirmada ? 'border-exito bg-exito-suave text-exito' : 'border-neutro bg-neutro-suave text-neutro'
  return (
    <span className={`inline-flex items-center gap-1 rounded-lg border px-2 py-0.5 text-sm font-bold ${clases}`}>
      {cita.confirmada && <CheckCircle2 className="h-4 w-4" aria-hidden="true" />}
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
  const refDetalle = useRef(null)

  useEffect(() => {
    let activo = true
    setLoading(true)
    setError(null)
    obtenerMiPerfil()
      .then((medico) => listarCitasPorMedico(medico.id, page))
      .then((data) => { if (activo) setCitas(data) })
      .catch(() => { if (activo) setError('No se pudo cargar la agenda del día.') })
      .finally(() => { if (activo) setLoading(false) })
    return () => { activo = false }
  }, [page])

  const seleccionada = citas?.contenido?.find((c) => c.id === seleccionadaId) || null

  const actualizarCita = useCallback((id, cambios) => {
    setCitas((prev) => prev && {
      ...prev,
      contenido: prev.contenido.map((c) => (c.id === id ? { ...c, ...cambios } : c)),
    })
  }, [])

  const seleccionar = (cita) => {
    setSeleccionadaId(cita.id)
    setMensajeAccion(null)
    setCorreccion({
      gravedad: cita.gravedad || '',
      minutos: cita.tiempoEstimadoMin ? String(cita.tiempoEstimadoMin) : '',
    })
    requestAnimationFrame(() => refDetalle.current?.focus())
  }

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

  const estimar = () => ejecutar('estimar', async () => {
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
  const errorGravedad = validarSeleccion(correccion.gravedad, 'Seleccione un nivel de triaje')

  const confirmarEstimacionCita = (e) => {
    e.preventDefault()
    if (!minutosValidos || errorGravedad) return
    ejecutar('confirmar', async () => {
      const res = await confirmarEstimacion(seleccionada.id, correccion.gravedad, Number(correccion.minutos))
      actualizarCita(seleccionada.id, {
        gravedad: res.gravedad,
        tiempoEstimadoMin: res.tiempoEstimadoMin,
        confirmada: res.confirmada,
      })
    }, 'Estimación confirmada.')
  }

  const confirmarCita = () => ejecutar('cita', async () => {
    const res = await cambiarEstadoCita(seleccionada.id, 'CONFIRMADA')
    actualizarCita(seleccionada.id, { estado: res.estado })
  }, 'Cita confirmada.')

  const subtitulo = new Date().toLocaleDateString('es-MX', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' })

  if (loading) return <Layout title="Agenda del día" subtitle={subtitulo}><LoadingSpinner /></Layout>
  if (error) return <Layout title="Agenda del día" subtitle={subtitulo}><Alerta tipo="error">{error}</Alerta></Layout>

  const hayCitasEnOtraFecha = !!filtroFecha && (citas?.contenido?.length ?? 0) > 0
  const citasFiltradas = (citas?.contenido || []).filter((cita) => {
    const coincideNombre = cita.pacienteNombre.toLowerCase().includes(buscador.toLowerCase())
    const coincideEstado = filtroEstado === 'TODOS' || cita.estado === filtroEstado
    const coincideFecha = !filtroFecha || cita.fechaHora.startsWith(filtroFecha)
    return coincideNombre && coincideEstado && coincideFecha
  })
  const activa = seleccionada && (seleccionada.estado === 'PENDIENTE' || seleccionada.estado === 'CONFIRMADA')

  return (
    <Layout title="Agenda del día" subtitle={subtitulo}>
      <div className="grid grid-cols-1 items-start gap-6 lg:grid-cols-12">
        <section className="min-w-0 rounded-2xl border border-borde bg-superficie lg:col-span-8">
          <div className="grid grid-cols-1 gap-4 border-b border-borde px-4 py-4 sm:px-6 md:grid-cols-3">
            <CampoTexto id="buscar" etiqueta="Buscar paciente" type="search" icono={Search} placeholder="Nombre del paciente"
                        value={buscador} onChange={(e) => setBuscador(e.target.value)} />
            <CampoSeleccion id="filtro-estado" etiqueta="Estado" instruccion="Seleccione un estado"
                            opciones={OPCIONES_FILTRO_ESTADO} valor={filtroEstado} onCambio={setFiltroEstado} />
            <CampoTexto id="filtro-fecha" etiqueta="Fecha" type="date" icono={Calendar}
                        value={filtroFecha} onChange={(e) => setFiltroFecha(e.target.value)} />
          </div>

          {citasFiltradas.length === 0 ? (
            <div className="p-4">
              <EmptyState
                icon={Calendar}
                title={filtroFecha ? `Sin citas el ${formatoFechaLarga(filtroFecha)}` : 'Sin citas'}
                description={hayCitasEnOtraFecha
                  ? `Esta página tiene ${citas.contenido.length} cita(s) en otras fechas.`
                  : 'No hay citas que coincidan con los filtros.'}
              >
                {hayCitasEnOtraFecha && (
                  <Boton variante="secundario" icono={Calendar} onClick={() => setFiltroFecha('')}>Ver todas las fechas</Boton>
                )}
              </EmptyState>
            </div>
          ) : (
            <>
              <ContenedorDesplazable etiqueta="Tabla de citas" claseInterior="p-3 md:p-0">
                <table className="tabla-responsiva w-full min-w-[44rem] text-left text-base">
                  <thead className="bg-superficie-alterna">
                    <tr>
                      <th scope="col" className="px-4 py-3 font-bold">Hora</th>
                      <th scope="col" className="px-4 py-3 font-bold">Paciente</th>
                      <th scope="col" className="px-4 py-3 font-bold">Triaje</th>
                      <th scope="col" className="px-4 py-3 font-bold">Duración</th>
                      <th scope="col" className="px-4 py-3 font-bold">Estado</th>
                      <th scope="col" className="px-4 py-3 font-bold">Acción</th>
                    </tr>
                  </thead>
                  <tbody>
                    {citasFiltradas.map((cita) => (
                      <tr key={cita.id}
                          className={`border-t border-borde align-top ${seleccionadaId === cita.id ? 'bg-primario-suave' : ''}`}>
                        <td data-etiqueta="Hora" className="whitespace-nowrap px-4 py-3 font-bold tabular-nums">{horaCorta(cita.fechaHora)}</td>
                        <td data-etiqueta="Paciente" className="px-4 py-3">
                          <span className="block font-bold">{cita.pacienteNombre}</span>
                          <span className="block text-sm text-texto-suave">{cita.contextoSalud || 'Sin motivo registrado'}</span>
                        </td>
                        <td data-etiqueta="Triaje" className="px-4 py-3">
                          <div className="flex flex-col items-start gap-1">
                            <InsigniaTriaje gravedad={cita.gravedad} />
                            <OrigenEtiqueta cita={cita} />
                          </div>
                        </td>
                        <td data-etiqueta="Duración" className="px-4 py-3 tabular-nums">{cita.tiempoEstimadoMin ? `${cita.tiempoEstimadoMin} min` : '—'}</td>
                        <td data-etiqueta="Estado" className="px-4 py-3"><EstadoCitaBadge estado={cita.estado} /></td>
                        <td data-acciones="" className="px-4 py-3">
                          <Boton variante="secundario" icono={Eye} ancho="movil" onClick={() => seleccionar(cita)}
                                 aria-pressed={seleccionadaId === cita.id}>
                            Ver detalle<span className="sr-only"> de {cita.pacienteNombre}</span>
                          </Boton>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </ContenedorDesplazable>
              <Pagination page={citas.paginaActual} totalPages={citas.totalPaginas} totalElements={citas.totalElementos}
                          size={citas.tamanoPagina} onPageChange={setPage} />
            </>
          )}
        </section>

        <aside className="space-y-6 lg:col-span-4">
          <section ref={refDetalle} tabIndex={-1} aria-label="Detalle de la cita" className="rounded-2xl border border-borde bg-superficie">
            {!seleccionada ? (
              <p className="p-6 text-center text-base text-texto-suave">Elija «Ver detalle» en una cita para revisarla aquí.</p>
            ) : (
              <>
                <div className="border-b border-borde px-5 py-5">
                  <p className="text-base font-bold text-texto-suave">Cita de las {horaCorta(seleccionada.fechaHora)} h</p>
                  <h2 className="mt-1 text-2xl font-bold">{seleccionada.pacienteNombre}</h2>
                  <div className="mt-2 flex flex-wrap items-center gap-2">
                    <EstadoCitaBadge estado={seleccionada.estado} />
                    <span className="text-base text-texto-suave">Cita número {seleccionada.id}</span>
                  </div>
                  {seleccionada.estado === 'PENDIENTE' && (
                    <Boton variante="secundario" icono={CalendarCheck} ancho="completo" className="mt-4"
                           cargando={procesando === 'cita'} textoCargando="Confirmando…"
                           disabled={!!procesando && procesando !== 'cita'} onClick={confirmarCita}>
                      Confirmar cita
                    </Boton>
                  )}
                </div>

                {mensajeAccion && (
                  <div className="px-5 pt-4">
                    <Alerta tipo={mensajeAccion.tipo === 'error' ? 'error' : 'exito'}>{mensajeAccion.texto}</Alerta>
                  </div>
                )}

                <div className="border-b border-borde px-5 py-5">
                  <h3 className="text-lg font-bold">Motivo de consulta</h3>
                  <p className="mt-2 text-base">{seleccionada.contextoSalud || 'Sin notas registradas.'}</p>
                </div>

                <div className="border-b border-borde px-5 py-5">
                  <h3 className="text-lg font-bold">Signos vitales de esta visita</h3>
                  <dl className="mt-3 grid grid-cols-1 gap-3 sm:grid-cols-3 lg:grid-cols-1 xl:grid-cols-3">
                    <div>
                      <dt className="text-sm font-bold text-texto-suave">Peso (kg)</dt>
                      <dd className="text-lg font-bold tabular-nums">{seleccionada.pesoKg ?? '—'}</dd>
                    </div>
                    <div>
                      <dt className="text-sm font-bold text-texto-suave">Sistólica (mmHg)</dt>
                      <dd className="text-lg font-bold tabular-nums">{seleccionada.presionSistolica ?? '—'}</dd>
                    </div>
                    <div>
                      <dt className="text-sm font-bold text-texto-suave">Diastólica (mmHg)</dt>
                      <dd className="text-lg font-bold tabular-nums">{seleccionada.presionDiastolica ?? '—'}</dd>
                    </div>
                  </dl>

                  {activa && (
                    <Boton icono={Zap} ancho="completo" className="mt-4" cargando={procesando === 'estimar'}
                           textoCargando="Estimando…" disabled={!!procesando && procesando !== 'estimar'} onClick={estimar}>
                      {seleccionada.gravedad ? 'Recalcular estimación' : 'Estimar con IA'}
                    </Boton>
                  )}
                </div>

                {seleccionada.gravedad && (
                  <div className="border-b border-borde px-5 py-5">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <h3 className="text-lg font-bold">Estimación de consulta</h3>
                      <OrigenEtiqueta cita={seleccionada} />
                    </div>
                    <dl className="mt-4 grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-1 xl:grid-cols-2">
                      <div className="rounded-xl bg-superficie-alterna px-4 py-3">
                        <dt className="text-sm font-bold text-texto-suave">Triaje final</dt>
                        <dd className="mt-2"><InsigniaTriaje gravedad={seleccionada.gravedad} /></dd>
                      </div>
                      <div className="rounded-xl bg-superficie-alterna px-4 py-3">
                        <dt className="text-sm font-bold text-texto-suave">Duración final</dt>
                        <dd className="mt-1 text-2xl font-bold tabular-nums">{seleccionada.tiempoEstimadoMin} min</dd>
                      </div>
                    </dl>
                    {seleccionada.gravedadSugerida && (
                      <p className="mt-3 text-base text-texto-suave">
                        Sugerido por el sistema ({seleccionada.origen === 'IA' ? 'IA' : 'respaldo determinista'}):{' '}
                        {nivelTriaje(seleccionada.gravedadSugerida)?.etiqueta.toLowerCase() || seleccionada.gravedadSugerida},{' '}
                        {seleccionada.tiempoSugeridoMin} min.
                      </p>
                    )}
                  </div>
                )}

                {seleccionada.gravedad && activa && (
                  <form onSubmit={confirmarEstimacionCita} className="space-y-4 px-5 py-5" noValidate>
                    <h3 className="text-lg font-bold">Confirmar o corregir estimación</h3>
                    <CampoSeleccion id="correccion-gravedad" etiqueta="Nivel de triaje" instruccion="Seleccione un nivel de triaje"
                                    opciones={OPCIONES_TRIAJE} valor={correccion.gravedad} error={errorGravedad}
                                    onCambio={(v) => setCorreccion((c) => ({ ...c, gravedad: v, minutos: String(nivelTriaje(v)?.duracionMin ?? c.minutos) }))} />
                    <CampoTexto id="correccion-minutos" etiqueta="Minutos de consulta" type="number" inputMode="numeric"
                                min={1} max={240} step={1} value={correccion.minutos}
                                onChange={(e) => setCorreccion((c) => ({ ...c, minutos: e.target.value }))}
                                ayuda="Número entero entre 1 y 240."
                                error={!minutosValidos ? 'Indique un número entero de minutos entre 1 y 240.' : undefined} />
                    <Boton type="submit" icono={Save} ancho="completo" cargando={procesando === 'confirmar'} textoCargando="Guardando…"
                           disabled={!minutosValidos || !!errorGravedad || (!!procesando && procesando !== 'confirmar')}
                           motivoDeshabilitado={!minutosValidos || errorGravedad ? 'Corrija el nivel de triaje y los minutos para confirmar.' : undefined}>
                      Confirmar estimación
                    </Boton>
                    <p className="text-base text-texto-suave">
                      El nivel y los minutos confirmados ordenan la sala de espera. Es una referencia operativa, no un diagnóstico.
                    </p>
                  </form>
                )}
              </>
            )}
          </section>
          <LeyendaTriaje />
        </aside>
      </div>
    </Layout>
  )
}
