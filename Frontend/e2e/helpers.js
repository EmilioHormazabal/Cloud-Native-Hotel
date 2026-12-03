export async function setAuth(page, enabled) {
  await page.addInitScript((value) => {
    localStorage.setItem('e2e-auth', value)
  }, enabled ? 'on' : 'off')
}

const servicios = [
  {
    id: 1,
    tipoServicio: 'Habitación',
    nombre: 'Suite Alba',
    descripcion: 'Vista al jardín, cama king y desayuno de autor.',
    precio: 250000,
    capacidad: 2,
    disponible: true,
  },
  {
    id: 2,
    tipoServicio: 'Bienestar',
    nombre: 'Spa Sereno',
    descripcion: 'Rituales de relajación y aguas termales privadas.',
    precio: 75000,
    capacidad: 1,
    disponible: true,
  },
]

const dashboard = {
  usuario: { datos: { id: 1, nombre: 'Emilio' } },
  reservas: {
    datos: [{
      id: 8,
      fechaReserva: '2026-11-10',
      fechaTermino: '2026-11-12',
      tipoReserva: 'Doble',
      cantidadPersonas: 2,
      valorFinal: 120000,
      estadoPago: 'CONFIRMADO',
    }],
  },
  servicios: { datos: servicios },
}

export async function mockApi(page) {
  await page.route('**/api/v1/**', async (route) => {
    const url = new URL(route.request().url())

    if (url.pathname.endsWith('/servicio/list')) {
      await route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify(servicios) })
      return
    }

    if (url.pathname.endsWith('/bff/dashboard')) {
      await route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify(dashboard) })
      return
    }

    if (url.pathname.endsWith('/broker-admin/kafka/summary')) {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          brokers: 3,
          topics: 4,
          grupos: 2,
          lagTotal: 0,
          reservasProcesadas: 7,
          pagosProcesados: 5,
          ultimoEvento: 'pago:evt-demo',
          ultimoEventoEn: '2026-11-07T04:00:00Z',
          detalleGrupos: [{ grupo: 'analytics-group', estado: 'STABLE', miembros: 3, lagTotal: 0 }],
        }),
      })
      return
    }

    if (url.pathname.includes('/broker-admin/queues/')) {
      const nombre = url.pathname.split('/').pop()
      await route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ nombre, mensajes: 0, consumidores: 1 }) })
      return
    }

    if (url.pathname.endsWith('/reserva/disponibles')) {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify([{ id: 1, nombre: 'Suite Alba', tipoServicio: 'habitacion', precio: 250000, capacidad: 2, disponible: true }]),
      })
      return
    }

    if (url.pathname.endsWith('/reserva/self')) {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          id: 10,
          tipoReserva: 'Suite Alba',
          fechaReserva: '2026-12-15',
          fechaTermino: '2026-12-17',
          noches: 2,
          valorFinal: 500000,
          estadoPago: 'PENDIENTE',
        }),
      })
      return
    }

    if (url.pathname.includes('/pago/self')) {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify({
          id: 10,
          tipoReserva: 'Suite Alba',
          fechaReserva: '2026-12-15',
          fechaTermino: '2026-12-17',
          noches: 2,
          valorFinal: 500000,
          estadoPago: 'CONFIRMADO',
          referenciaPago: 'ref-e2e',
        }),
      })
      return
    }

    if (/\/reserva\/\d+\/eventos$/.test(url.pathname)) {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify([
          {
            id: 15, tipo: 'RESERVA_CREADA', estado: 'ENVIADO', intentos: 0,
            creadoEn: '2026-11-30T06:26:33', enviadoEn: '2026-11-30T06:26:36',
            destino: 'Rabbit + Kafka', eventId: null,
          },
          {
            id: 16, tipo: 'PAGO_CONFIRMADO', estado: 'ENVIADO', intentos: 0,
            creadoEn: '2026-11-30T06:26:38', enviadoEn: '2026-11-30T06:26:40',
            destino: 'Kafka (pagos)', eventId: null,
          },
        ]),
      })
      return
    }

    if (url.pathname.endsWith('/reserva/list')) {
      await route.fulfill({
        status: 200,
        contentType: 'application/json',
        body: JSON.stringify([{
          id: 8,
          idUsuario: 2,
          fechaReserva: '2026-11-10',
          fechaTermino: '2026-11-12',
          noches: 2,
          tipoReserva: 'Doble',
          cantidadPersonas: 2,
          valorFinal: 120000,
          estadoPago: 'CONFIRMADO',
        }]),
      })
      return
    }

    await route.fulfill({ status: 404, contentType: 'application/json', body: '{}' })
  })
}
