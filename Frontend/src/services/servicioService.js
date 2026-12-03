import { apiRequest } from '../auth/apiClient'
import { environment } from '../utils/environment'
import { normalizarId } from '../utils/id'

const BASE = environment.apiBaseUrl

function requerirId(id) {
    const idSeguro = normalizarId(id)
    if (idSeguro === null) throw new Error('ID de servicio inválido')
    return idSeguro
}

export async function listarServicios() {
    return apiRequest({ baseURL: BASE, url: '/api/v1/servicio/list' })
}

export async function obtenerServicio(id) {
    return apiRequest({ baseURL: BASE, url: `/api/v1/servicio/get/${requerirId(id)}` })
}

export async function registrarServicio(servicio) {
    return apiRequest({ baseURL: BASE, url: '/api/v1/servicio/post', method: 'post', data: servicio })
}

export async function modificarServicio(id, servicio) {
    return apiRequest({ baseURL: BASE, url: `/api/v1/servicio/put/${requerirId(id)}`, method: 'put', data: servicio })
}

export async function eliminarServicio(id) {
    return apiRequest({ baseURL: BASE, url: `/api/v1/servicio/delete/${requerirId(id)}`, method: 'delete' })
}
