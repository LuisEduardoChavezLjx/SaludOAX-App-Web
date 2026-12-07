import { useState, useEffect, useCallback } from 'react'
import { Pencil, RotateCcw, Search, Stethoscope, UserPlus, UserX } from 'lucide-react'
import axiosClient from '../api/axiosClient'
import { listarEspecialidades } from '../api/especialidadService'
import { ModalNuevoMedico } from '../components/ModalNuevoMedico'
import Layout from '../components/Layout'
import Boton from '../components/Boton'
import Alerta from '../components/Alerta'
import CampoTexto from '../components/CampoTexto'
import CampoSeleccion from '../components/CampoSeleccion'
import ContenedorDesplazable from '../components/ContenedorDesplazable'
import DialogoConfirmacion from '../components/DialogoConfirmacion'
import EmptyState from '../components/EmptyState'
import EtiquetaEspecialidad from '../components/EtiquetaEspecialidad'
import LoadingSpinner from '../components/LoadingSpinner'
import Pagination from '../components/Pagination'

const TAMANO_PAGINA = 10

export default function AdminMedicos() {
  const [medicos, setMedicos] = useState([])
  const [pagina, setPagina] = useState(0)
  const [totalPaginas, setTotalPaginas] = useState(1)
  const [totalElementos, setTotalElementos] = useState(0)
  const [cargando, setCargando] = useState(true)
  const [error, setError] = useState('')

  const [busqueda, setBusqueda] = useState('')
  const [filtroEspecialidad, setFiltroEspecialidad] = useState('TODAS')
  const [especialidades, setEspecialidades] = useState([])
  const [medicoSeleccionado, setMedicoSeleccionado] = useState(null)
  const [modalAbierto, setModalAbierto] = useState(false)
  const [medicoADesactivar, setMedicoADesactivar] = useState(null)
  const [desactivando, setDesactivando] = useState(false)
  const [errorDesactivar, setErrorDesactivar] = useState('')
  const [reactivandoId, setReactivandoId] = useState(null)

  const cargarMedicos = useCallback(async () => {
    setCargando(true)
    setError('')
    try {
      const { data } = await axiosClient.get('/admin/medicos', {
        params: {
          page: pagina,
          size: TAMANO_PAGINA,
          busqueda: busqueda || undefined,
          especialidad: filtroEspecialidad === 'TODAS' ? undefined : filtroEspecialidad,
        },
      })
      setMedicos(data.contenido)
      setTotalPaginas(data.totalPaginas)
      setTotalElementos(data.totalElementos)
    } catch {
      setError('No se pudieron cargar los médicos. Intente de nuevo.')
    } finally {
      setCargando(false)
    }
  }, [pagina, busqueda, filtroEspecialidad])

  useEffect(() => {
    cargarMedicos()
  }, [cargarMedicos])

  useEffect(() => {
    listarEspecialidades().then(setEspecialidades).catch(() => setEspecialidades([]))
  }, [])

  async function confirmarDesactivar() {
    setDesactivando(true)
    setErrorDesactivar('')
    try {
      await axiosClient.patch(`/admin/medicos/${medicoADesactivar.id}/desactivar`)
      setMedicoADesactivar(null)
      cargarMedicos()
    } catch (err) {
      setErrorDesactivar(err.response?.data?.mensaje || 'No se pudo desactivar al médico.')
    } finally {
      setDesactivando(false)
    }
  }

  async function reactivar(medicoId) {
    setReactivandoId(medicoId)
    try {
      await axiosClient.patch(`/admin/medicos/${medicoId}/reactivar`)
      cargarMedicos()
    } catch (err) {
      setError(err.response?.data?.mensaje || 'No se pudo reactivar al médico.')
    } finally {
      setReactivandoId(null)
    }
  }

  const abrirModal = (medico) => {
    setMedicoSeleccionado(medico)
    setModalAbierto(true)
  }

  const cerrarModal = () => {
    setModalAbierto(false)
    setMedicoSeleccionado(null)
  }

  const opcionesEspecialidad = [
    { valor: 'TODAS', texto: 'Todas las especialidades' },
    ...especialidades.map((e) => ({ valor: String(e.id), texto: e.nombre })),
  ]

  return (
    <Layout title="Gestión de médicos"
            accion={<Boton icono={UserPlus} onClick={() => abrirModal(null)} ancho="movil">Nuevo médico</Boton>}>
      <div className="grid grid-cols-1 items-start gap-6 lg:grid-cols-12">
        <section className="min-w-0 rounded-2xl border border-borde bg-superficie lg:col-span-8">
          <div className="grid grid-cols-1 gap-4 border-b border-borde px-4 py-4 sm:px-6 md:grid-cols-2">
            <CampoTexto id="buscar-medico" etiqueta="Buscar por nombre o cédula" type="search" icono={Search}
                        placeholder="Nombre o cédula" value={busqueda}
                        onChange={(e) => { setPagina(0); setBusqueda(e.target.value) }} />
            <CampoSeleccion id="filtro-especialidad" etiqueta="Especialidad" instruccion="Seleccione una especialidad"
                            opciones={opcionesEspecialidad} valor={filtroEspecialidad}
                            onCambio={(v) => { setPagina(0); setFiltroEspecialidad(v) }} />
          </div>

          {error && <div className="px-4 pt-4 sm:px-6"><Alerta tipo="error">{error}</Alerta></div>}

          {cargando ? (
            <LoadingSpinner texto="Cargando médicos…" />
          ) : medicos.length === 0 ? (
            <div className="p-4"><EmptyState icon={Stethoscope} title="Sin resultados" description="No se encontraron médicos con estos filtros." /></div>
          ) : (
            <ContenedorDesplazable etiqueta="Tabla de médicos" claseInterior="p-3 md:p-0">
              <table className="tabla-responsiva w-full min-w-[48rem] text-left text-base">
                <thead className="bg-superficie-alterna">
                  <tr>
                    <th scope="col" className="px-4 py-3 font-bold">Médico</th>
                    <th scope="col" className="px-4 py-3 font-bold">Especialidades</th>
                    <th scope="col" className="px-4 py-3 font-bold">Consultorio</th>
                    <th scope="col" className="px-4 py-3 font-bold">Acciones</th>
                  </tr>
                </thead>
                <tbody>
                  {medicos.map((m) => {
                    const adicionales = (m.especialidadesAdicionales || []).filter((e) => e.nombre !== m.especialidad)
                    return (
                      <tr key={m.id} className="border-t border-borde align-top">
                        <td data-etiqueta="Médico" className="px-4 py-3">
                          <span className="block font-bold">{m.nombre}</span>
                          <span className="block text-sm text-texto-suave">Cédula: {m.cedula || '—'}</span>
                          {!m.activo && (
                            <span className="mt-1 inline-flex rounded-lg border border-neutro bg-neutro-suave px-2 py-0.5 text-sm font-bold text-neutro">Inactivo</span>
                          )}
                        </td>
                        <td data-etiqueta="Especialidades" className="px-4 py-3">
                          <div className="flex flex-wrap justify-end gap-1.5 md:justify-start">
                            {m.especialidad && <EtiquetaEspecialidad nombre={m.especialidad} />}
                            {adicionales.slice(0, 3).map((e) => <EtiquetaEspecialidad key={e.id} nombre={e.nombre} />)}
                            {adicionales.length > 3 && (
                              <span className="text-sm font-bold text-texto-suave">y {adicionales.length - 3} más</span>
                            )}
                          </div>
                        </td>
                        <td data-etiqueta="Consultorio" className="px-4 py-3">{m.consultorio || '—'}</td>
                        <td data-acciones="" className="px-4 py-3">
                          <div className="flex flex-col gap-2 xl:flex-row">
                            <Boton variante="secundario" icono={Pencil} ancho="movil" onClick={() => abrirModal(m)}>
                              Editar<span className="sr-only"> a {m.nombre}</span>
                            </Boton>
                            {m.activo ? (
                              <Boton variante="peligro" icono={UserX} ancho="movil"
                                     onClick={() => { setErrorDesactivar(''); setMedicoADesactivar(m) }}>
                                Desactivar<span className="sr-only"> a {m.nombre}</span>
                              </Boton>
                            ) : (
                              <Boton variante="secundario" icono={RotateCcw} ancho="movil"
                                     cargando={reactivandoId === m.id} textoCargando="Reactivando…"
                                     onClick={() => reactivar(m.id)}>
                                Reactivar<span className="sr-only"> a {m.nombre}</span>
                              </Boton>
                            )}
                          </div>
                        </td>
                      </tr>
                    )
                  })}
                </tbody>
              </table>
            </ContenedorDesplazable>
          )}

          <Pagination page={pagina} totalPages={totalPaginas} totalElements={totalElementos} size={TAMANO_PAGINA}
                      pageLabel="Médicos" onPageChange={setPagina} />
        </section>

        <aside className="space-y-6 lg:col-span-4">
          <section className="tarjeta">
            <h2 className="text-xl font-bold">Resultado de la búsqueda</h2>
            <p className="mt-3 text-base text-texto-suave">Médicos que coinciden con los filtros</p>
            <p className="text-4xl font-bold tabular-nums text-primario">{totalElementos}</p>
          </section>

          <section className="tarjeta">
            <h2 className="text-xl font-bold">Reglas de negocio</h2>
            <ul className="mt-3 list-disc space-y-2 pl-5 text-base">
              <li>La contraseña inicial debe tener mínimo 8 caracteres, una mayúscula, un número y un carácter especial.</li>
              <li>La cédula profesional es obligatoria y no puede repetirse entre médicos.</li>
              <li>Los pacientes solo pueden agendar en franjas de 30 minutos dentro de los horarios registrados y con al menos 15 minutos de anticipación.</li>
              <li>Al desactivar, el médico no puede iniciar sesión, sus sesiones dejan de ser aceptadas y no recibe nuevas citas.</li>
              <li>Al reactivar recupera su consultorio, especialidades y horarios.</li>
            </ul>
          </section>
        </aside>
      </div>

      <ModalNuevoMedico
        abierto={modalAbierto}
        onCerrar={cerrarModal}
        onGuardado={() => { cerrarModal(); cargarMedicos() }}
        datosIniciales={medicoSeleccionado}
      />

      <DialogoConfirmacion
        abierto={!!medicoADesactivar}
        titulo="Desactivar médico"
        mensaje={medicoADesactivar
          ? `¿Desea desactivar a ${medicoADesactivar.nombre}? Perderá acceso al sistema y no recibirá nuevas citas.`
          : ''}
        textoConfirmar="Sí, desactivar"
        iconoConfirmar={UserX}
        textoCancelar="No, conservar activo"
        textoCargando="Desactivando…"
        cargando={desactivando}
        error={errorDesactivar}
        onConfirmar={confirmarDesactivar}
        onCancelar={() => setMedicoADesactivar(null)}
      />
    </Layout>
  )
}
