import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import Reservas from './Reservas'
import { obtenerDashboard } from '../services/bffService'
import { cancelarReservaSelf, pagarReservaSelf } from '../services/reservaService'

vi.mock('../services/bffService', () => ({
  obtenerDashboard: vi.fn(),
}))

vi.mock('../services/reservaService', () => ({
  pagarReservaSelf: vi.fn(),
  cancelarReservaSelf: vi.fn(),
}))

function renderReservas() {
  return render(
    <MemoryRouter>
      <Reservas />
    </MemoryRouter>,
  )
}

describe('Reservas', () => {
  beforeEach(() => {
    pagarReservaSelf.mockResolvedValue({})
    cancelarReservaSelf.mockResolvedValue({})
    obtenerDashboard.mockResolvedValue({
      reservas: {
        datos: [{
          id: 8,
          fechaReserva: '2026-11-10',
          fechaTermino: '2026-11-12',
          tipoReserva: 'Doble',
          cantidadPersonas: 2,
          valorFinal: 120000,
          estadoPago: 'PENDIENTE',
        }],
      },
    })
  })

  it('muestra las reservas del dashboard', async () => {
    renderReservas()
    expect(await screen.findByText('Reserva #8')).toBeInTheDocument()
    expect(screen.getByText('2026-11-10')).toBeInTheDocument()
  })

  it('guarda el id de la reserva para el detalle', async () => {
    const user = userEvent.setup()
    renderReservas()
    await screen.findByText('Reserva #8')
    await user.click(screen.getByRole('button', { name: 'Ver detalle' }))
    expect(localStorage.getItem('ID_R')).toBe('8')
  })

  it('muestra estado vacío', async () => {
    obtenerDashboard.mockResolvedValue({ reservas: { datos: [] } })
    renderReservas()
    expect(await screen.findByText('No tienes reservas registradas.')).toBeInTheDocument()
  })

  it('muestra error del dashboard', async () => {
    obtenerDashboard.mockRejectedValue(new Error('sin conexión'))
    renderReservas()
    expect(await screen.findByText(/No se pudieron cargar las reservas/)).toBeInTheDocument()
  })

  it('paga una reserva pendiente y recarga', async () => {
    const pendiente = {
      id: 8,
      fechaReserva: '2026-11-10',
      fechaTermino: '2026-11-12',
      tipoReserva: 'Doble',
      cantidadPersonas: 2,
      valorFinal: 120000,
      estadoPago: 'PENDIENTE',
    }
    obtenerDashboard
      .mockResolvedValueOnce({ reservas: { datos: [pendiente] } })
      .mockResolvedValueOnce({ reservas: { datos: [{ ...pendiente, estadoPago: 'CONFIRMADO' }] } })
    const user = userEvent.setup()
    renderReservas()
    await screen.findByText('Reserva #8')
    await user.click(screen.getByRole('button', { name: 'Pagar' }))
    expect(pagarReservaSelf).toHaveBeenCalledWith(8, 'TARJETA')
    expect(await screen.findByText('CONFIRMADO')).toBeInTheDocument()
  })

  it('muestra un mensaje claro si falla el pago', async () => {
    pagarReservaSelf.mockRejectedValue({ response: { data: { message: 'La reserva ya fue pagada' } } })
    const user = userEvent.setup()
    renderReservas()
    await screen.findByText('Reserva #8')
    await user.click(screen.getByRole('button', { name: 'Pagar' }))
    expect(await screen.findByText(/No se pudo pagar la reserva: La reserva ya fue pagada/)).toBeInTheDocument()
  })

  it('cancela una reserva pendiente y recarga', async () => {
    const pendiente = {
      id: 8,
      fechaReserva: '2026-11-10',
      fechaTermino: '2026-11-12',
      tipoReserva: 'Doble',
      cantidadPersonas: 2,
      valorFinal: 120000,
      estadoPago: 'PENDIENTE',
    }
    obtenerDashboard
      .mockResolvedValueOnce({ reservas: { datos: [pendiente] } })
      .mockResolvedValueOnce({ reservas: { datos: [] } })
    const user = userEvent.setup()
    renderReservas()
    await screen.findByText('Reserva #8')
    await user.click(screen.getByRole('button', { name: 'Cancelar' }))
    expect(cancelarReservaSelf).toHaveBeenCalledWith(8)
    expect(await screen.findByText('No tienes reservas registradas.')).toBeInTheDocument()
  })

  it('muestra un mensaje claro si falla la cancelacion', async () => {
    cancelarReservaSelf.mockRejectedValue({ response: { data: { message: 'La reserva ya esta pagada' } } })
    const user = userEvent.setup()
    renderReservas()
    await screen.findByText('Reserva #8')
    await user.click(screen.getByRole('button', { name: 'Cancelar' }))
    expect(await screen.findByText(/No se pudo cancelar la reserva: La reserva ya esta pagada/)).toBeInTheDocument()
  })
})
