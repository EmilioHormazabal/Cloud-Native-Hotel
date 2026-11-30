import { apiRequest } from '../auth/apiClient'
import { environment } from '../utils/environment'

const BASE = environment.apiBaseUrl

export async function listarDisponibles(fechaReserva, fechaTermino) {
    const params = new URLSearchParams({ fechaReserva, fechaTermino })
    return apiRequest({ baseURL: BASE, url: `/api/v1/reserva/disponibles?${params.toString()}` })
}

export async function crearReservaSelf(reserva) {
    return apiRequest({ baseURL: BASE, url: '/api/v1/reserva/self', method: 'post', data: reserva })
}

export async function pagarReservaSelf(id, metodoPago) {
    return apiRequest({ baseURL: BASE, url: `/api/v1/reserva/${id}/pago/self`, method: 'put', data: { metodoPago } })
}

export async function cancelarReservaSelf(id) {
    return apiRequest({ baseURL: BASE, url: `/api/v1/reserva/${id}/self`, method: 'delete' })
}

export async function listarEventosReserva(id) {
    return apiRequest({ baseURL: BASE, url: `/api/v1/reserva/${id}/eventos` })
}

export async function listarReservasAdmin() {
    return apiRequest({ baseURL: BASE, url: '/api/v1/reserva/list' })
}
