import { beforeEach, describe, expect, it, vi } from 'vitest'
import { apiRequest } from '../auth/apiClient'
import { obtenerDashboard } from './bffService'
import { cancelarReservaSelf, crearReservaSelf, listarDisponibles, listarEventosReserva, listarReservasAdmin, pagarReservaSelf } from './reservaService'
import {
  eliminarServicio,
  listarServicios,
  modificarServicio,
  obtenerServicio,
  registrarServicio,
} from './servicioService'

vi.mock('../auth/apiClient', () => ({
  apiRequest: vi.fn(),
}))

describe('servicios', () => {
  beforeEach(() => {
    apiRequest.mockResolvedValue({})
  })

  it('arma las rutas de servicios', async () => {
    const body = { nombre: 'Spa' }
    await listarServicios()
    await obtenerServicio(4)
    await registrarServicio(body)
    await modificarServicio(4, body)
    await eliminarServicio(4)

    expect(apiRequest).toHaveBeenNthCalledWith(1, expect.objectContaining({ url: '/api/v1/servicio/list' }))
    expect(apiRequest).toHaveBeenNthCalledWith(2, expect.objectContaining({ url: '/api/v1/servicio/get/4' }))
    expect(apiRequest).toHaveBeenNthCalledWith(3, expect.objectContaining({ url: '/api/v1/servicio/post', method: 'post', data: body }))
    expect(apiRequest).toHaveBeenNthCalledWith(4, expect.objectContaining({ url: '/api/v1/servicio/put/4', method: 'put', data: body }))
    expect(apiRequest).toHaveBeenNthCalledWith(5, expect.objectContaining({ url: '/api/v1/servicio/delete/4', method: 'delete' }))
  })

  it('arma la ruta del dashboard', async () => {
    await obtenerDashboard()
    expect(apiRequest).toHaveBeenCalledWith(expect.objectContaining({ url: '/api/v1/bff/dashboard' }))
  })

  it('arma las rutas de reservas', async () => {
    const body = { idServicio: 1, fechaReserva: '2026-12-15', fechaTermino: '2026-12-17', cantidadPersonas: 2 }
    await listarDisponibles('2026-12-15', '2026-12-17')
    await crearReservaSelf(body)
    await pagarReservaSelf(10, 'TARJETA')
    await cancelarReservaSelf(10)
    await listarReservasAdmin()

    expect(apiRequest).toHaveBeenNthCalledWith(1, expect.objectContaining({
      url: '/api/v1/reserva/disponibles?fechaReserva=2026-12-15&fechaTermino=2026-12-17',
    }))
    expect(apiRequest).toHaveBeenNthCalledWith(2, expect.objectContaining({
      url: '/api/v1/reserva/self', method: 'post', data: body,
    }))
    expect(apiRequest).toHaveBeenNthCalledWith(3, expect.objectContaining({
      url: '/api/v1/reserva/10/pago/self', method: 'put', data: { metodoPago: 'TARJETA' },
    }))
    expect(apiRequest).toHaveBeenNthCalledWith(4, expect.objectContaining({
      url: '/api/v1/reserva/10/self', method: 'delete',
    }))
    expect(apiRequest).toHaveBeenNthCalledWith(5, expect.objectContaining({
      url: '/api/v1/reserva/list',
    }))
  })

  it('arma la ruta de eventos de una reserva', async () => {
    await listarEventosReserva(10)
    expect(apiRequest).toHaveBeenCalledWith(expect.objectContaining({
      url: '/api/v1/reserva/10/eventos',
    }))
  })

  it('rechaza ids invalidos de servicio', async () => {
    await expect(obtenerServicio('../../1')).rejects.toThrow('ID de servicio inválido')
    await expect(modificarServicio(0, {})).rejects.toThrow('ID de servicio inválido')
    await expect(eliminarServicio(null)).rejects.toThrow('ID de servicio inválido')
  })
})
