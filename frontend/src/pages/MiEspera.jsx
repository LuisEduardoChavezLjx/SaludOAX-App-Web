import { useState, useEffect, useRef } from 'react'
import { CalendarPlus, Clock, ClipboardList, Users } from 'lucide-react'
import Layout from '../components/Layout'
import InsigniaTriaje from '../components/InsigniaTriaje'
import LeyendaTriaje from '../components/LeyendaTriaje'
import LoadingSpinner from '../components/LoadingSpinner'
import EmptyState from '../components/EmptyState'
import Alerta from '../components/Alerta'
import Boton from '../components/Boton'
import { obtenerMiTurno } from '../api/salaEsperaService'

const INTERVALO_ACTUALIZACION_MS = 15000

export default function MiEspera() {
  const [turno, setTurno] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)
  const refTurno = useRef(null)

  useEffect(() => {
    const cargar = async () => {
      try {
        const data = await obtenerMiTurno()
        refTurno.current = data
        setTurno(data)
        setError(null)
      } catch (err) {
        if (!refTurno.current) setError(err.response?.data?.mensaje || 'No se pudo cargar su turno.')
      } finally {
        setLoading(false)
      }
    }
    cargar()
    const id = setInterval(cargar, INTERVALO_ACTUALIZACION_MS)
    return () => clearInterval(id)
  }, [])

  if (loading) return <Layout title="Mi turno"><LoadingSpinner /></Layout>
  if (error) return <Layout title="Mi turno"><Alerta tipo="error">{error}</Alerta></Layout>

  if (!turno) {
    return (
      <Layout title="Mi turno">
        <EmptyState icon={ClipboardList} title="No está en la sala de espera"
                    description="Su turno aparece aquí cuando el personal registra su llegada el día de la cita.">
          <Boton icono={CalendarPlus} to="/agendar-cita">Agendar cita</Boton>
        </EmptyState>
      </Layout>
    )
  }

  return (
    <Layout title="Mi turno" subtitle="Sala de espera · se actualiza cada 15 segundos">
      <div className="grid grid-cols-1 items-start gap-6 lg:grid-cols-12">
        <section className="space-y-6 lg:col-span-8">
          <div className="rounded-2xl bg-primario-oscuro p-6 text-center text-white sm:p-8" aria-live="polite">
            <p className="text-lg font-bold">Su lugar en la fila</p>
            <p className="mt-2 text-5xl font-bold tabular-nums">{turno.posicion || '—'}</p>
            <p className="mt-4 text-lg">
              Tiempo estimado de espera:{' '}
              <span className="font-bold tabular-nums">{turno.minutosEsperaEstimados || 0} minutos</span>
            </p>
          </div>

          <div className="tarjeta">
            <h2 className="text-xl font-bold">Su nivel de atención</h2>
            <div className="mt-3"><InsigniaTriaje gravedad={turno.gravedad} completa /></div>
            {turno.horaLlegada && (
              <p className="mt-4 flex items-center gap-2 text-base">
                <Clock className="h-5 w-5 text-texto-suave" aria-hidden="true" />
                Llegó a las {new Date(turno.horaLlegada).toLocaleTimeString('es-MX', { hour: '2-digit', minute: '2-digit' })} h
              </p>
            )}
          </div>
        </section>

        <aside className="space-y-6 lg:col-span-4">
          <LeyendaTriaje />
          <section className="tarjeta">
            <h2 className="flex items-center gap-2 text-xl font-bold">
              <Users className="h-6 w-6 text-texto-suave" aria-hidden="true" />
              ¿Cómo funciona?
            </h2>
            <p className="mt-3 text-base">
              La fila se ordena por nivel de atención, no por hora de llegada. Las personas con mayor urgencia pasan primero.
            </p>
          </section>
          <section className="tarjeta">
            <h2 className="flex items-center gap-2 text-xl font-bold">
              <Clock className="h-6 w-6 text-texto-suave" aria-hidden="true" />
              Mientras espera
            </h2>
            <ul className="mt-3 list-disc space-y-2 pl-5 text-base">
              <li>Esté atento a que lo llamen.</li>
              <li>Puede salir de la sala, pero regrese antes de su turno.</li>
              <li>Si se siente peor, avise de inmediato al personal.</li>
            </ul>
          </section>
        </aside>
      </div>
    </Layout>
  )
}
