import { render, screen } from '@testing-library/react'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import EventosReserva from './EventosReserva'
import { listarEventosReserva } from '../services/reservaService'

vi.mock('../services/reservaService', () => ({
  listarEventosReserva: vi.fn(),
}))

function renderEventos(reservaId = 11) {
  return render(<EventosReserva reservaId={reservaId} />)
}

describe('EventosReserva', () => {
  beforeEach(() => {
    listarEventosReserva.mockResolvedValue([])
  })

  it('no consulta si falta la reserva', () => {
    renderEventos(null)

    expect(screen.getByRole('heading', { name: 'Eventos de mi reserva' })).toBeInTheDocument()
    expect(screen.getByText('Aún no hay eventos registrados para esta reserva.')).toBeInTheDocument()
    expect(listarEventosReserva).not.toHaveBeenCalled()
  })

  it('muestra el estado vacío con una lista vacía', async () => {
    renderEventos()

    expect(await screen.findByText('Aún no hay eventos registrados para esta reserva.')).toBeInTheDocument()
  })

  it('tolera una respuesta que no es arreglo', async () => {
    listarEventosReserva.mockResolvedValue({})

    renderEventos()

    expect(await screen.findByText('Aún no hay eventos registrados para esta reserva.')).toBeInTheDocument()
  })

  it('muestra el mensaje del backend si falla la consulta', async () => {
    listarEventosReserva.mockRejectedValue({ response: { data: { message: 'fallo de red' } } })

    renderEventos()

    expect(await screen.findByText(/No se pudieron cargar los eventos: fallo de red/)).toBeInTheDocument()
  })

  it('muestra el mensaje del error si no viene del backend', async () => {
    listarEventosReserva.mockRejectedValue(new Error('sin conexión'))

    renderEventos()

    expect(await screen.findByText(/No se pudieron cargar los eventos: sin conexión/)).toBeInTheDocument()
  })

  it('formatea un timestamp con zona explícita', async () => {
    listarEventosReserva.mockResolvedValue([{
      id: 21,
      tipo: 'RESERVA_CANCELADA',
      estado: 'ENVIADO',
      destino: 'Kafka (reservas)',
      creadoEn: '2026-11-30T08:03:36Z',
      enviadoEn: '2026-11-30T08:03:36Z',
      eventId: 'evt-z',
    }])

    renderEventos()

    expect(await screen.findByText('Reserva cancelada')).toBeInTheDocument()
    expect(screen.getByText('evt-z')).toBeInTheDocument()
    expect(screen.getAllByText(/30-11-26/).length).toBeGreaterThanOrEqual(1)
  })

  it('muestra estados, destinos y fallbacks de los eventos', async () => {    listarEventosReserva.mockResolvedValue([
      {
        id: 17,
        tipo: 'RESERVA_CREADA',
        estado: 'ENVIADO',
        destino: null,
        creadoEn: null,
        enviadoEn: 'fecha-invalida',
        eventId: 'evt-1',
      },
      {
        id: 18,
        tipo: 'TIPO_DESCONOCIDO',
        estado: 'ESTADO_DESCONOCIDO',
        destino: 'Kafka',
        creadoEn: '2026-11-30T08:03:36.572227',
        enviadoEn: null,
        eventId: null,
      },
      {
        id: 19,
        tipo: 'PAGO_CONFIRMADO',
        estado: 'PENDIENTE',
        destino: 'Kafka (pagos)',
        creadoEn: '2026-11-30T08:03:36.572227',
        enviadoEn: null,
        eventId: null,
      },
    ])

    renderEventos()

    expect(await screen.findByText('Reserva creada')).toBeInTheDocument()
    expect(screen.getAllByText('Publicado').length).toBeGreaterThanOrEqual(1)
    expect(screen.getByText('Pendiente de publicar')).toBeInTheDocument()
    expect(screen.getByText('TIPO_DESCONOCIDO')).toBeInTheDocument()
    expect(screen.getByText('ESTADO_DESCONOCIDO')).toBeInTheDocument()
    expect(screen.getByText('ID Kafka')).toBeInTheDocument()
    expect(screen.getByText('evt-1')).toBeInTheDocument()
    expect(screen.getByText('fecha-invalida')).toBeInTheDocument()
    expect(screen.getAllByText('—').length).toBeGreaterThanOrEqual(1)
    expect(screen.getAllByText(/30-11-26/).length).toBeGreaterThanOrEqual(1)
  })
})
