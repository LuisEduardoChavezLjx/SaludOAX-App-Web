import axios from 'axios'

export const EVENTO_AVISO = 'saludoax:aviso'

const axiosClient = axios.create({
    baseURL: import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api',
})

axiosClient.interceptors.request.use((config) => {
    const token = localStorage.getItem('saludoax_token')
    if (token) {
        config.headers.Authorization = `Bearer ${token}`
    }
    return config
})

export function manejarErrorRespuesta(error) {
    const estado = error.response?.status
    const url = error.config?.url || ''
    const mensaje = error.response?.data?.mensaje

    if (estado === 401 && !url.includes('/auth/login')) {
        localStorage.removeItem('saludoax_token')
        localStorage.removeItem('saludoax_user')
        if (window.location.pathname !== '/login') {
            window.location.href = '/login'
        }
    } else if ((estado === 403 || estado === 409) && mensaje && !url.includes('/auth/')) {
        window.dispatchEvent(new CustomEvent(EVENTO_AVISO, { detail: { estado, mensaje } }))
    }
    return Promise.reject(error)
}

axiosClient.interceptors.response.use((response) => response, manejarErrorRespuesta)

export default axiosClient
