import { useEffect, useState } from 'react'
import { Calendar, CalendarPlus, Clock, Stethoscope, XCircle } from 'lucide-react'
import { listarCitasPorPaciente, cambiarEstadoCita } from '../api/citaService'
import { obtenerMiPerfil } from '../api/pacienteService'
import Layout from '../components/Layout'
import EstadoCitaBadge from '../components/EstadoCitaBadge'
import EtiquetaEspecialidad from '../components/EtiquetaEspecialidad'
import Pagination from '../components/Pagination'
import DialogoConfirmacion from '../components/DialogoConfirmacion'
import Boton from '../components/Boton'
import Alerta from '../components/Alerta'
import EmptyState from '../components/EmptyState'
import LoadingSpinner from '../components/LoadingSpinner'

const TAMANO_PAGINA = 5

function fechaLarga(fechaHora) {
  return new Date(fechaHora).toLocaleDateString('es-MX', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' })
}

function fechaCorta(fechaHora) {
  return new Date(fechaHora).toLocaleDateString('es-MX', { day: 'numeric', month: 'long' })
}

function hora(fechaHora) {
  return new Date(fechaHora).toLocaleTimeString('es-MX', { hour: '2-digit', minute: '2-digit' })
}

export default function MisCitas() {
  const [pagina, setPagina] = useState(0)
  const [data, setData] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [citaACancelar, setCitaACancelar] = useState(null)
  const [cancelando, setCancelando] = useState(false)
  const [errorCancelar, setErrorCancelar] = useState('')
  const [pacienteId, setPacienteId] = useState(null)

  useEffect(() => {
    obtenerMiPerfil()
      .then((perfil) => setPacienteId(perfil.id))
      .catch(() => {
        setError('No se pudo cargar su perfil de paciente. Complete primero sus datos de salud.')
        setLoading(false)
      })
  }, [])

  useEffect(() => {
    if (!pacienteId) return
    cargar(pagina)
  }, [pacienteId, pagina])

  const cargar = async (page) => {
    setLoading(true)
    setError('')
    try {
      setData(await listarCitasPorPaciente(pacienteId, page, TAMANO_PAGINA))
    } catch {
      setError('No se pudieron cargar las citas. Intente de nuevo.')
    } finally {
      setLoading(false)
    }
  }

  const confirmarCancelacion = async () => {
    setCancelando(true)
    setErrorCancelar('')
    try {
      await cambiarEstadoCita(citaACancelar.id, 'CANCELADA')
      setCitaACancelar(null)
      cargar(pagina)
    } catch (err) {
      setErrorCancelar(err.response?.data?.mensaje || 'No se pudo cancelar la cita.')
    } finally {
      setCancelando(false)
    }
  }

  const citas = data?.contenido || []

  return (
    <Layout title="Mis citas" subtitle="Consulte y administre sus citas médicas"
            accion={<Boton icono={CalendarPlus} to="/agendar-cita" ancho="movil">Agendar cita</Boton>}>
      {error && <Alerta tipo="error" className="mb-6">{error}</Alerta>}

      {loading && <LoadingSpinner texto="Cargando citas…" />}

      {!loading && data && citas.length === 0 && (
        <EmptyState icon={Calendar} title="No tiene citas registradas" description="Agende su primera cita médica.">
          <Boton icono={CalendarPlus} to="/agendar-cita">Agendar cita</Boton>
        </EmptyState>
      )}

      {!loading && citas.length > 0 && (
        <ul className="space-y-4">
          {citas.map((cita) => (
            <li key={cita.id} className="tarjeta flex flex-col gap-4 md:flex-row md:items-center md:justify-between">
              <div className="min-w-0 space-y-2">
                <p className="flex items-center gap-2 text-lg font-bold first-letter:uppercase">
                  <Calendar className="h-5 w-5 shrink-0 text-primario" aria-hidden="true" />
                  <span className="first-letter:uppercase">{fechaLarga(cita.fechaHora)}</span>
                </p>
                <p className="flex items-center gap-2 text-base">
                  <Clock className="h-5 w-5 shrink-0 text-texto-suave" aria-hidden="true" />
                  {hora(cita.fechaHora)} h
                </p>
                {cita.medicoNombre && (
                  <p className="flex items-center gap-2 text-base">
                    <Stethoscope className="h-5 w-5 shrink-0 text-texto-suave" aria-hidden="true" />
                    {cita.medicoNombre}
                  </p>
                )}
                <div className="flex flex-wrap items-center gap-2">
                  <EstadoCitaBadge estado={cita.estado} />
                  {cita.especialidad && <EtiquetaEspecialidad nombre={cita.especialidad} />}
                </div>
                {cita.estado === 'CANCELADA' && cita.motivoCancelacion && (
                  <p className="text-base text-texto"><span className="font-bold">Motivo:</span> {cita.motivoCancelacion}</p>
                )}
              </div>

              {(cita.estado === 'PENDIENTE' || cita.estado === 'CONFIRMADA') && (
                <Boton variante="peligro" icono={XCircle} onClick={() => { setErrorCancelar(''); setCitaACancelar(cita) }} ancho="movil">
                  Cancelar cita
                </Boton>
              )}
            </li>
          ))}
        </ul>
      )}

      {data && (
        <Pagination page={data.paginaActual || 0} totalPages={data.totalPaginas || 1}
                    totalElements={data.totalElementos || 0} size={TAMANO_PAGINA} onPageChange={setPagina} />
      )}

      <DialogoConfirmacion
        abierto={!!citaACancelar}
        titulo="Cancelar cita"
        mensaje={citaACancelar
          ? `¿Desea cancelar la cita del ${fechaCorta(citaACancelar.fechaHora)} a las ${hora(citaACancelar.fechaHora)}? Esta acción no se puede deshacer.`
          : ''}
        textoConfirmar="Sí, cancelar cita"
        iconoConfirmar={XCircle}
        textoCargando="Cancelando…"
        cargando={cancelando}
        error={errorCancelar}
        onConfirmar={confirmarCancelacion}
        onCancelar={() => setCitaACancelar(null)}
      />
    </Layout>
  )
}
