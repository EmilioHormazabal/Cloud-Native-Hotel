import { describe, expect, it, vi } from 'vitest'
import { bootstrapApp } from './bootstrap'

describe('bootstrapApp', () => {
  it('renderiza cuando MSAL inicializa', async () => {
    const root = document.createElement('div')
    const initialize = vi.fn().mockResolvedValue(undefined)
    const render = vi.fn()

    await bootstrapApp({ root, initialize, render })

    expect(initialize).toHaveBeenCalledOnce()
    expect(render).toHaveBeenCalledOnce()
  })

  it('muestra el fallback y permite recargar cuando MSAL falla', async () => {
    const root = document.createElement('div')
    const initialize = vi.fn().mockRejectedValue(new Error('MSAL no disponible'))
    const render = vi.fn()
    const onReload = vi.fn()
    vi.spyOn(console, 'error').mockImplementation(() => {})

    await bootstrapApp({ root, initialize, render, onReload })

    expect(render).not.toHaveBeenCalled()
    expect(root).toHaveTextContent('No se pudo iniciar la aplicación')
    const boton = root.querySelector('button')
    expect(boton).toHaveTextContent('Recargar')
    boton.click()
    expect(onReload).toHaveBeenCalledOnce()
  })

  it('usa document.body si falta el root', async () => {
    document.body.innerHTML = ''
    const initialize = vi.fn()
    const render = vi.fn()
    vi.spyOn(console, 'error').mockImplementation(() => {})

    await bootstrapApp({ root: null, initialize, render })

    expect(initialize).not.toHaveBeenCalled()
    expect(render).not.toHaveBeenCalled()
    expect(document.body).toHaveTextContent('No se pudo iniciar la aplicación')
  })
})
