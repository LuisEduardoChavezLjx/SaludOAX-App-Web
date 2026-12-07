import { useEffect, useState, useCallback } from 'react'
import { Pencil, RotateCcw, Search, UserPlus, UserX, Users } from 'lucide-react'
import axiosClient from '../api/axiosClient'
import { useAuth } from '../context/AuthContext'
import { ModalNuevoUsuario, OPCIONES_ROL } from '../components/ModalNuevoUsuario'
import Layout from '../components/Layout'
import Boton from '../components/Boton'
import Alerta from '../components/Alerta'
import CampoTexto from '../components/CampoTexto'
import CampoSeleccion from '../components/CampoSeleccion'
import ContenedorDesplazable from '../components/ContenedorDesplazable'
import DialogoConfirmacion from '../components/DialogoConfirmacion'
import EmptyState from '../components/EmptyState'
import LoadingSpinner from '../components/LoadingSpinner'
import Pagination from '../components/Pagination'

const TAMANO_PAGINA = 10
const OPCIONES_FILTRO_ROL = [{ valor: 'TODOS', texto: 'Todos los roles' }, ...OPCIONES_ROL]
const OPCIONES_FILTRO_ESTADO = [
  { valor: 'TODOS', texto: 'Todos los estados' },
  { valor: 'true', texto: 'Activo' },
  { valor: 'false', texto: 'Inactivo' },
]

function etiquetaRol(rol) {
  return OPCIONES_ROL.find((o) => o.valor === rol)?.texto || rol
}

export default function AdminUsuarios() {
  const { user } = useAuth()

  const [usuarios, setUsuarios] = useState([])
  const [pagina, setPagina] = useState(0)
  const [totalPaginas, setTotalPaginas] = useState(1)
  const [totalElementos, setTotalElementos] = useState(0)
  const [cargando, setCargando] = useState(true)
  const [error, setError] = useState('')

  const [busqueda, setBusqueda] = useState('')
  const [filtroRol, setFiltroRol] = useState('TODOS')
  const [filtroEstado, setFiltroEstado] = useState('TODOS')

  const [modalAbierto, setModalAbierto] = useState(false)
  const [usuarioSeleccionado, setUsuarioSeleccionado] = useState(null)
  const [usuarioADesactivar, setUsuarioADesactivar] = useState(null)
  const [desactivando, setDesactivando] = useState(false)
  const [errorDesactivar, setErrorDesactivar] = useState('')
  const [reactivandoId, setReactivandoId] = useState(null)

  const cargarUsuarios = useCallback(async () => {
    setCargando(true)
    setError('')
    try {
      const { data } = await axiosClient.get('/admin/usuarios', {
        params: {
          page: pagina,
          size: TAMANO_PAGINA,
          busqueda: busqueda || undefined,
          rol: filtroRol === 'TODOS' ? undefined : filtroRol,
          activo: filtroEstado === 'TODOS' ? undefined : filtroEstado,
        },
      })
      setUsuarios(data.contenido)
      setTotalPaginas(data.totalPaginas)
      setTotalElementos(data.totalElementos)
    } catch {
      setError('No se pudieron cargar los usuarios. Intente de nuevo.')
    } finally {
      setCargando(false)
    }
  }, [pagina, busqueda, filtroRol, filtroEstado])

  useEffect(() => {
    cargarUsuarios()
  }, [cargarUsuarios])

  async function confirmarDesactivar() {
    setDesactivando(true)
    setErrorDesactivar('')
    try {
      await axiosClient.patch(`/admin/usuarios/${usuarioADesactivar.id}/desactivar`)
      setUsuarioADesactivar(null)
      cargarUsuarios()
    } catch (err) {
      setErrorDesactivar(err.response?.data?.mensaje || 'No se pudo desactivar el usuario.')
    } finally {
      setDesactivando(false)
    }
  }

  async function reactivar(usuarioId) {
    setReactivandoId(usuarioId)
    try {
      await axiosClient.patch(`/admin/usuarios/${usuarioId}/reactivar`)
      cargarUsuarios()
    } catch (err) {
      setError(err.response?.data?.mensaje || 'No se pudo reactivar el usuario.')
    } finally {
      setReactivandoId(null)
    }
  }

  const abrirModal = (usuario) => {
    setUsuarioSeleccionado(usuario)
    setModalAbierto(true)
  }

  const cerrarModal = () => {
    setModalAbierto(false)
    setUsuarioSeleccionado(null)
  }

  return (
    <Layout title="Gestión de usuarios"
            accion={<Boton icono={UserPlus} onClick={() => abrirModal(null)} ancho="movil">Nuevo usuario</Boton>}>
      <div className="grid grid-cols-1 items-start gap-6 lg:grid-cols-12">
        <section className="min-w-0 rounded-2xl border border-borde bg-superficie lg:col-span-8">
          <div className="grid grid-cols-1 gap-4 border-b border-borde px-4 py-4 sm:px-6 md:grid-cols-3">
            <CampoTexto id="buscar" etiqueta="Buscar por correo" type="search" inputMode="email" icono={Search}
                        placeholder="correo@saludoax.me" value={busqueda}
                        onChange={(e) => { setPagina(0); setBusqueda(e.target.value) }} />
            <CampoSeleccion id="filtro-rol" etiqueta="Rol" instruccion="Seleccione un rol" opciones={OPCIONES_FILTRO_ROL}
                            valor={filtroRol} onCambio={(v) => { setPagina(0); setFiltroRol(v) }} />
            <CampoSeleccion id="filtro-estado" etiqueta="Estado" instruccion="Seleccione un estado" opciones={OPCIONES_FILTRO_ESTADO}
                            valor={filtroEstado} onCambio={(v) => { setPagina(0); setFiltroEstado(v) }} />
          </div>

          {error && <div className="px-4 pt-4 sm:px-6"><Alerta tipo="error">{error}</Alerta></div>}

          {cargando ? (
            <LoadingSpinner texto="Cargando usuarios…" />
          ) : usuarios.length === 0 ? (
            <div className="p-4"><EmptyState icon={Users} title="Sin resultados" description="No se encontraron usuarios con estos filtros." /></div>
          ) : (
            <ContenedorDesplazable etiqueta="Tabla de usuarios" claseInterior="p-3 md:p-0">
              <table className="tabla-responsiva w-full min-w-[44rem] text-left text-base">
                <thead className="bg-superficie-alterna">
                  <tr>
                    <th scope="col" className="px-4 py-3 font-bold">Usuario</th>
                    <th scope="col" className="px-4 py-3 font-bold">Rol</th>
                    <th scope="col" className="px-4 py-3 font-bold">Estado</th>
                    <th scope="col" className="px-4 py-3 font-bold">Acciones</th>
                  </tr>
                </thead>
                <tbody>
                  {usuarios.map((u) => {
                    const esUnoMismo = u.email === user?.email
                    return (
                      <tr key={u.id} className="border-t border-borde align-top">
                        <td data-etiqueta="Usuario" className="px-4 py-3">
                          <span className="block font-bold">{u.nombre}</span>
                          <span className="block break-all text-sm text-texto-suave">{u.email}</span>
                        </td>
                        <td data-etiqueta="Rol" className="px-4 py-3">{etiquetaRol(u.rol)}</td>
                        <td data-etiqueta="Estado" className="px-4 py-3">
                          <span className={`inline-flex items-center rounded-lg border px-2 py-1 text-sm font-bold ${
                            u.activo ? 'border-exito bg-exito-suave text-exito' : 'border-neutro bg-neutro-suave text-neutro'
                          }`}>
                            {u.activo ? 'Activo' : 'Inactivo'}
                          </span>
                        </td>
                        <td data-acciones="" className="px-4 py-3">
                          <div className="flex flex-col gap-2 xl:flex-row">
                            <Boton variante="secundario" icono={Pencil} ancho="movil" onClick={() => abrirModal(u)}>
                              Editar<span className="sr-only"> a {u.nombre}</span>
                            </Boton>
                            {u.activo ? (
                              <Boton variante="peligro" icono={UserX} ancho="movil" disabled={esUnoMismo}
                                     motivoDeshabilitado="No puede desactivar su propia cuenta."
                                     onClick={() => { setErrorDesactivar(''); setUsuarioADesactivar(u) }}>
                                Desactivar<span className="sr-only"> a {u.nombre}</span>
                              </Boton>
                            ) : (
                              <Boton variante="secundario" icono={RotateCcw} ancho="movil"
                                     cargando={reactivandoId === u.id} textoCargando="Reactivando…"
                                     onClick={() => reactivar(u.id)}>
                                Reactivar<span className="sr-only"> a {u.nombre}</span>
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
                      pageLabel="Usuarios" onPageChange={setPagina} />
        </section>

        <aside className="space-y-6 lg:col-span-4">
          <section className="tarjeta">
            <h2 className="text-xl font-bold">Resultado de la búsqueda</h2>
            <p className="mt-3 text-base text-texto-suave">Usuarios que coinciden con los filtros</p>
            <p className="text-4xl font-bold tabular-nums text-primario">{totalElementos}</p>
          </section>

          <section className="tarjeta">
            <h2 className="text-xl font-bold">Reglas de negocio</h2>
            <ul className="mt-3 list-disc space-y-2 pl-5 text-base">
              <li>Un administrador no puede desactivar su propia cuenta.</li>
              <li>La contraseña inicial debe tener mínimo 8 caracteres, una mayúscula, un número y un carácter especial.</li>
              <li>El correo identifica al usuario y no puede repetirse.</li>
              <li>Al desactivar una cuenta ya no puede iniciar sesión y sus sesiones abiertas dejan de ser aceptadas.</li>
              <li>La baja es lógica: al reactivar recupera su mismo rol y perfil. El rol no se cambia después del alta.</li>
            </ul>
          </section>
        </aside>
      </div>

      <ModalNuevoUsuario
        abierto={modalAbierto}
        onCerrar={cerrarModal}
        onCreado={() => { cerrarModal(); cargarUsuarios() }}
        datosIniciales={usuarioSeleccionado}
      />

      <DialogoConfirmacion
        abierto={!!usuarioADesactivar}
        titulo="Desactivar usuario"
        mensaje={usuarioADesactivar
          ? `¿Desea desactivar la cuenta de ${usuarioADesactivar.nombre}? Ya no podrá iniciar sesión hasta que se reactive.`
          : ''}
        textoConfirmar="Sí, desactivar"
        iconoConfirmar={UserX}
        textoCancelar="No, conservar activa"
        textoCargando="Desactivando…"
        cargando={desactivando}
        error={errorDesactivar}
        onConfirmar={confirmarDesactivar}
        onCancelar={() => setUsuarioADesactivar(null)}
      />
    </Layout>
  )
}
