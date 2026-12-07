import axiosClient from './axiosClient'

export async function estimarCita(citaId) {
    const { data } = await axiosClient.post(`/citas/${citaId}/estimar`)
    return data
}

export async function confirmarEstimacion(citaId, gravedad, tiempoEstimadoMin) {
    const { data } = await axiosClient.put(`/citas/${citaId}/estimacion/confirmacion`, { gravedad, tiempoEstimadoMin })
    return data
}
