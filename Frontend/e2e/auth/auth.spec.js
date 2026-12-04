import { expect, test } from '@playwright/test'
import { mockApi, setAuth } from '../helpers'

test.beforeEach(async ({ page }) => {
  await setAuth(page, true)
  await mockApi(page)
})

const casosNavegacion = [
  {
    nombre: 'servicios autenticado muestra el catálogo',
    ruta: '/servicios',
    verificar: async (page) => {
      await expect(page.getByRole('heading', { name: 'Servicios' })).toBeVisible()
      await expect(page.getByRole('heading', { name: 'Suite Alba' })).toBeVisible()
    },
  },
  {
    nombre: 'reservas autenticado muestra la reserva y su estado',
    ruta: '/mis_reservas',
    verificar: async (page) => {
      await expect(page.getByRole('heading', { name: 'Mis Reservas' })).toBeVisible()
      await expect(page.getByText('Reserva #8')).toBeVisible()
      await expect(page.getByText('CONFIRMADO')).toBeVisible()
    },
  },
  {
    nombre: 'mi cuenta muestra perfil y resumen',
    ruta: '/mi_cuenta',
    verificar: async (page) => {
      await expect(page.getByRole('heading', { name: 'Mi cuenta' })).toBeVisible()
      await expect(page.getByText('admin@e2e.test')).toBeVisible()
      await expect(page.getByText('2 servicios')).toBeVisible()
    },
  },
  {
    nombre: 'panel admin muestra el catálogo administrable',
    ruta: '/PanelAdministradores',
    verificar: async (page) => {
      await expect(page.getByRole('heading', { name: 'Panel admin' })).toBeVisible()
      await expect(page.getByRole('button', { name: 'Registrar servicio' })).toBeVisible()
      await expect(page.getByRole('heading', { name: 'Suite Alba' })).toBeVisible()
    },
  },
]

for (const caso of casosNavegacion) {
  test(caso.nombre, async ({ page }) => {
    await page.goto(caso.ruta)
    await caso.verificar(page)
  })
}

const casosVisuales = [
  { nombre: '@visual servicios desktop', ruta: '/servicios', captura: 'servicios-1440.png' },
  { nombre: '@visual reservas desktop', ruta: '/mis_reservas', captura: 'reservas-1440.png' },
  { nombre: '@visual cuenta desktop', ruta: '/mi_cuenta', captura: 'cuenta-1440.png' },
  { nombre: '@visual panel admin desktop', ruta: '/PanelAdministradores', captura: 'admin-1440.png' },
]

for (const caso of casosVisuales) {
  test(caso.nombre, async ({ page }) => {
    await page.goto(caso.ruta)
    await expect(page).toHaveScreenshot(caso.captura)
  })
}

test('mensajeria muestra Rabbit y Kafka en vivo', async ({ page }) => {
  await page.goto('/mensajeria')
  await expect(page.getByRole('heading', { name: 'Mensajería' })).toBeVisible()
  await expect(page.getByText('analytics-group')).toBeVisible()
  await expect(page.getByRole('heading', { name: 'Notificaciones' })).toBeVisible()
})

test('@visual mensajeria desktop', async ({ page }) => {
  await page.goto('/mensajeria')
  await expect(page).toHaveScreenshot('mensajeria-1440.png')
})
