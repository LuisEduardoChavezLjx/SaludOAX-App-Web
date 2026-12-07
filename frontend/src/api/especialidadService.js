import axiosClient from './axiosClient'

export async function listarEspecialidades() {
    const { data } = await axiosClient.get('/especialidades')
    return data
}
