import { fireEvent, render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import Reservar from './Reservar'
import { cancelarReservaSelf, crearReservaSelf, listarDisponibles, listarEventosReserva, pagarReservaSelf } from '../services/reservaService'

vi.mock('../services/reservaService', () => ({
  listarDisponibles: vi.fn(),
  crearReservaSelf: vi.fn(),
  pagarReservaSelf: vi.fn(),
  cancelarReservaSelf: vi.fn(),
  listarEventosReserva: vi.fn(),
}))

const RESERVA_PENDIENTE = {
  id: 10, tipoReserva: 'Suite Alba', fechaReserva: '2026-12-15', fechaTermino: '2026-12-17',
  noches: 2, valorFinal: 500000, estadoPago: 'PENDIENTE',
}

const RESERVA_PAGADA = {
  id: 10, tipoReserva: 'Suite Alba', fechaReserva: '2026-12-15', fechaTermino: '2026-12-17',
  noches: 2, valorFinal: 500000, estadoPago: 'CONFIRMADO', referenciaPago: 'ref-1',
}

const EVENTO_CREADA = {
  id: 15, tipo: 'RESERVA_CREADA', estado: 'ENVIADO', intentos: 0,
  creadoEn: '2026-11-30T06:26:33', enviadoEn: '2026-11-30T06:26:36',
  destino: 'Rabbit + Kafka', eventId: null,
}

const EVENTO_PAGO = {
  id: 16, tipo: 'PAGO_CONFIRMADO', estado: 'ENVIADO', intentos: 0,
  creadoEn: '2026-11-30T06:27:33', enviadoEn: '2026-11-30T06:27:36',
  destino: 'Rabbit + Kafka', eventId: null,
}

function renderReservar() {
  return render(
    <MemoryRouter>
      <Reservar />
    </MemoryRouter>,
  )
}

describe('Reservar', () => {
  beforeEach(() => {
    listarDisponibles.mockResolvedValue([
      { id: 1, nombre: 'Suite Alba', tipoServicio: 'habitacion', precio: 250000, capacidad: 2, disponible: true },
    ])
    crearReservaSelf.mockResolvedValue(RESERVA_PENDIENTE)
    pagarReservaSelf.mockResolvedValue(RESERVA_PAGADA)
    cancelarReservaSelf.mockResolvedValue({})
    listarEventosReserva.mockResolvedValue([EVENTO_CREADA])
  })

  it('busca disponibilidad, reserva y paga', async () => {
    listarEventosReserva
      .mockResolvedValueOnce([EVENTO_CREADA])
      .mockResolvedValueOnce([EVENTO_CREADA, EVENTO_PAGO])
    const user = userEvent.setup()
    renderReservar()
    fireEvent.change(screen.getByLabelText('Entrada'), { target: { value: '2026-12-15' } })
    fireEvent.change(screen.getByLabelText('Salida'), { target: { value: '2026-12-17' } })
    await user.click(screen.getByRole('button', { name: 'Buscar habitaciones' }))

    expect(await screen.findByRole('heading', { name: 'Suite Alba' })).toBeInTheDocument()
    expect(listarDisponibles).toHaveBeenCalledWith('2026-12-15', '2026-12-17')

    await user.click(screen.getByRole('button', { name: 'Reservar' }))
    expect(await screen.findByRole('heading', { name: 'Reserva creada' })).toBeInTheDocument()
    expect(await screen.findByRole('heading', { name: 'Eventos de mi reserva' })).toBeInTheDocument()
    expect(crearReservaSelf).toHaveBeenCalledWith({
      idServicio: 1,
      fechaReserva: '2026-12-15',
      fechaTermino: '2026-12-17',
      cantidadPersonas: 1,
    })

    await user.click(screen.getByRole('button', { name: 'Pagar ahora' }))
    expect(await screen.findByRole('heading', { name: 'Reserva confirmada' })).toBeInTheDocument()
    expect(screen.getByText('CONFIRMADO')).toBeInTheDocument()
    expect(await screen.findByText('Pago confirmado')).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Cancelar reserva' })).not.toBeInTheDocument()
    expect(pagarReservaSelf).toHaveBeenCalledWith(10, 'TARJETA')
  })

  it('bloquea cancelar mientras se esta pagando', async () => {
    let resolverPago
    pagarReservaSelf.mockImplementation(() => new Promise((resolve) => { resolverPago = resolve }))
    const user = userEvent.setup()
    renderReservar()
    fireEvent.change(screen.getByLabelText('Entrada'), { target: { value: '2026-12-15' } })
    fireEvent.change(screen.getByLabelText('Salida'), { target: { value: '2026-12-17' } })
    await user.click(screen.getByRole('button', { name: 'Buscar habitaciones' }))
    await screen.findByRole('heading', { name: 'Suite Alba' })
    await user.click(screen.getByRole('button', { name: 'Reservar' }))
    await screen.findByRole('heading', { name: 'Reserva creada' })

    await user.click(screen.getByRole('button', { name: 'Pagar ahora' }))
    expect(await screen.findByRole('button', { name: 'Pagando...' })).toBeDisabled()
    expect(screen.getByRole('button', { name: 'Cancelar reserva' })).toBeDisabled()

    resolverPago(RESERVA_PAGADA)
    expect(await screen.findByRole('heading', { name: 'Reserva confirmada' })).toBeInTheDocument()
  })

  it('bloquea pagar mientras se esta cancelando', async () => {
    let resolverCancelar
    cancelarReservaSelf.mockImplementation(() => new Promise((resolve) => { resolverCancelar = resolve }))
    const user = userEvent.setup()
    renderReservar()
    fireEvent.change(screen.getByLabelText('Entrada'), { target: { value: '2026-12-15' } })
    fireEvent.change(screen.getByLabelText('Salida'), { target: { value: '2026-12-17' } })
    await user.click(screen.getByRole('button', { name: 'Buscar habitaciones' }))
    await screen.findByRole('heading', { name: 'Suite Alba' })
    await user.click(screen.getByRole('button', { name: 'Reservar' }))
    await screen.findByRole('heading', { name: 'Reserva creada' })

    await user.click(screen.getByRole('button', { name: 'Cancelar reserva' }))
    expect(await screen.findByRole('button', { name: 'Cancelando...' })).toBeDisabled()
    expect(screen.getByRole('button', { name: 'Pagar ahora' })).toBeDisabled()

    resolverCancelar({})
    expect(await screen.findByRole('heading', { name: 'Reserva cancelada' })).toBeInTheDocument()
  })

  it('exige fecha de salida', async () => {
    renderReservar()
    fireEvent.change(screen.getByLabelText('Entrada'), { target: { value: '2026-12-15' } })
    fireEvent.submit(screen.getByRole('button', { name: 'Buscar habitaciones' }).closest('form'))

    expect(await screen.findByText(/Selecciona fecha de entrada y salida/)).toBeInTheDocument()
    expect(listarDisponibles).not.toHaveBeenCalled()
  })

  it('muestra el error del backend al reservar', async () => {
    listarDisponibles.mockResolvedValue([
      { id: 1, nombre: 'Suite Alba', tipoServicio: 'habitacion', precio: 250000, capacidad: 2, disponible: true },
    ])
    crearReservaSelf.mockRejectedValue({ response: { data: { message: 'La habitacion ya esta reservada' } } })
    const user = userEvent.setup()
    renderReservar()
    fireEvent.change(screen.getByLabelText('Entrada'), { target: { value: '2026-12-15' } })
    fireEvent.change(screen.getByLabelText('Salida'), { target: { value: '2026-12-17' } })
    await user.click(screen.getByRole('button', { name: 'Buscar habitaciones' }))
    await screen.findByRole('heading', { name: 'Suite Alba' })
    await user.click(screen.getByRole('button', { name: 'Reservar' }))

    expect(await screen.findByText(/La habitacion ya esta reservada/)).toBeInTheDocument()
  })

  it('no muestra cancelar en el formulario de busqueda', async () => {
    const user = userEvent.setup()
    renderReservar()
    fireEvent.change(screen.getByLabelText('Entrada'), { target: { value: '2026-12-15' } })
    fireEvent.change(screen.getByLabelText('Salida'), { target: { value: '2026-12-17' } })
    await user.click(screen.getByRole('button', { name: 'Buscar habitaciones' }))
    await screen.findByRole('heading', { name: 'Suite Alba' })

    expect(screen.queryByRole('button', { name: 'Cancelar' })).not.toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Volver a servicios' })).toBeInTheDocument()
  })

  it('cancela la reserva pendiente desde el exito', async () => {
    const user = userEvent.setup()
    renderReservar()
    fireEvent.change(screen.getByLabelText('Entrada'), { target: { value: '2026-12-15' } })
    fireEvent.change(screen.getByLabelText('Salida'), { target: { value: '2026-12-17' } })
    await user.click(screen.getByRole('button', { name: 'Buscar habitaciones' }))
    await screen.findByRole('heading', { name: 'Suite Alba' })
    await user.click(screen.getByRole('button', { name: 'Reservar' }))
    await screen.findByRole('heading', { name: 'Reserva creada' })

    await user.click(screen.getByRole('button', { name: 'Cancelar reserva' }))
    expect(await screen.findByRole('heading', { name: 'Reserva cancelada' })).toBeInTheDocument()
    expect(cancelarReservaSelf).toHaveBeenCalledWith(10)
  })

  it('muestra el error del backend al cancelar', async () => {
    cancelarReservaSelf.mockRejectedValue({ response: { data: { message: 'La reserva ya esta pagada' } } })
    const user = userEvent.setup()
    renderReservar()
    fireEvent.change(screen.getByLabelText('Entrada'), { target: { value: '2026-12-15' } })
    fireEvent.change(screen.getByLabelText('Salida'), { target: { value: '2026-12-17' } })
    await user.click(screen.getByRole('button', { name: 'Buscar habitaciones' }))
    await screen.findByRole('heading', { name: 'Suite Alba' })
    await user.click(screen.getByRole('button', { name: 'Reservar' }))
    await screen.findByRole('heading', { name: 'Reserva creada' })

    await user.click(screen.getByRole('button', { name: 'Cancelar reserva' }))
    expect(await screen.findByText(/La reserva ya esta pagada/)).toBeInTheDocument()
  })

  it('permite reservar otra desde el exito', async () => {
    const user = userEvent.setup()
    renderReservar()
    fireEvent.change(screen.getByLabelText('Entrada'), { target: { value: '2026-12-15' } })
    fireEvent.change(screen.getByLabelText('Salida'), { target: { value: '2026-12-17' } })
    await user.click(screen.getByRole('button', { name: 'Buscar habitaciones' }))
    await screen.findByRole('heading', { name: 'Suite Alba' })
    await user.click(screen.getByRole('button', { name: 'Reservar' }))
    await screen.findByRole('heading', { name: 'Reserva creada' })

    await user.click(screen.getByRole('button', { name: 'Reservar otra' }))
    expect(screen.getByRole('heading', { name: 'Reserva tu estadia' })).toBeInTheDocument()
  })
})
