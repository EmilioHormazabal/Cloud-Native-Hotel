import { expect, test } from '@playwright/test'
import { mockApi, setAuth } from '../helpers'

test.beforeEach(async ({ page }) => {
  await setAuth(page, true)
  await mockApi(page)
})

test('cliente reserva y paga desde la pantalla', async ({ page }) => {
  await page.goto('/reservar')
  await page.getByLabel('Entrada').fill('2026-12-15')
  await page.getByLabel('Salida').fill('2026-12-17')
  await page.getByRole('button', { name: 'Buscar habitaciones' }).click()

  await expect(page.getByRole('heading', { name: 'Suite Alba' })).toBeVisible()
  await page.getByRole('button', { name: 'Reservar' }).click()
  await expect(page.getByRole('heading', { name: 'Reserva creada' })).toBeVisible()

  await page.getByRole('button', { name: 'Pagar ahora' }).click()
  await expect(page.getByRole('heading', { name: 'Reserva confirmada' })).toBeVisible()
  await expect(page.getByText('CONFIRMADO', { exact: true })).toBeVisible()
  await expect(page.getByRole('heading', { name: 'Eventos de mi reserva' })).toBeVisible()
})
