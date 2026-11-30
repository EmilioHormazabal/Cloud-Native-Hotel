import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router-dom'
import { beforeEach, describe, expect, it, vi } from 'vitest'
import Panel_admin from './Panel_admin'
import { listarServicios } from '../services/servicioService'
import { listarReservasAdmin } from '../services/reservaService'

vi.mock('../services/servicioService', () => ({
  listarServicios: vi.fn(),
  obtenerServicio: vi.fn(),
  eliminarServicio: vi.fn(),
  registrarServicio: vi.fn(),
}))

vi.mock('../services/reservaService', () => ({
  listarReservasAdmin: vi.fn(),
}))

function renderPanel() {
  return render(
    <MemoryRouter>
      <Panel_admin />
    </MemoryRouter>,
  )
}

describe('Panel_admin', () => {
  beforeEach(() => {
    listarServicios.mockResolvedValue([
      { id: 1, nombre: 'Spa', descripcion: 'Relajación', precio: 50000, capacidad: 1 },
    ])
    listarReservasAdmin.mockResolvedValue([
      { id: 10, idUsuario: 2, fechaReserva: '2026-12-15', fechaTermino: '2026-12-17', noches: 2, tipoReserva: 'Suite Alba', cantidadPersonas: 2, valorFinal: 500000, estadoPago: 'CONFIRMADO' },
    ])
  })

  it('muestra servicios y el botón de registro', async () => {
    renderPanel()
    expect(await screen.findByRole('heading', { name: 'Spa' })).toBeInTheDocument()
    expect(screen.getByRole('button', { name: 'Registrar servicio' })).toBeInTheDocument()
  })

  it('abre el formulario de registro', async () => {
    const user = userEvent.setup()
    renderPanel()
    await user.click(screen.getByRole('button', { name: 'Registrar servicio' }))
    expect(screen.getByRole('button', { name: 'Cerrar' })).toBeInTheDocument()
  })

  it('muestra reservas y pagina', async () => {
    listarReservasAdmin.mockResolvedValue(Array.from({ length: 12 }, (_, indice) => ({
      id: indice + 1,
      idUsuario: 2,
      fechaReserva: '2026-12-15',
      fechaTermino: '2026-12-17',
      noches: 2,
      tipoReserva: `Tipo ${indice + 1}`,
      cantidadPersonas: 2,
      valorFinal: 100000,
      estadoPago: 'PENDIENTE',
    })))
    const user = userEvent.setup()
    renderPanel()
    expect(await screen.findByRole('heading', { name: 'Reservas' })).toBeInTheDocument()
    expect(screen.getByText('Pagina 1 de 2')).toBeInTheDocument()
    await user.click(screen.getByRole('button', { name: 'Siguiente' }))
    expect(screen.getByText('Pagina 2 de 2')).toBeInTheDocument()
  })
})
