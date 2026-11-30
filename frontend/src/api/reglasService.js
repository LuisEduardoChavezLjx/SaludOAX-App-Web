import axiosClient from './axiosClient'

// Motor de reglas de triage (solo ADMIN)

export async function obtenerReglasActivas() {
    const { data } = await axiosClient.get('/admin/reglas')
    return data
}

export async function compilarReglas(fuente) {
    const { data } = await axiosClient.post('/admin/reglas/compilar', { fuente })
    return data
}

export async function probarReglas(fuente, vitales) {
    const { data } = await axiosClient.post('/admin/reglas/probar', { fuente, ...vitales })
    return data
}

export async function guardarReglas(fuente) {
    const { data } = await axiosClient.put('/admin/reglas', { fuente })
    return data
}

export async function restaurarReglasPorDefecto() {
    const { data } = await axiosClient.post('/admin/reglas/restaurar')
    return data
}
