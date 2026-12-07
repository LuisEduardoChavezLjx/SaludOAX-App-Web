import axiosClient from './axiosClient'

export async function listarMedicos(page = 0, size = 10, filtros = {}) {
  const { data } = await axiosClient.get('/medicos', { params: { page, size, ...filtros } })
  return data
}

export async function obtenerMiPerfil() {
  const { data } = await axiosClient.get('/medicos/mi-perfil')
  return data
}

export async function obtenerDisponibilidad(medicoId, fecha) {
  const { data } = await axiosClient.get(`/medicos/${medicoId}/disponibilidad`, { params: { fecha } })
  return data
}
