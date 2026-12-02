import { beforeEach, describe, expect, it, vi } from 'vitest'

const mocks = vi.hoisted(() => ({
  bootstrapApp: vi.fn(),
  initialize: vi.fn(),
  createRoot: vi.fn(() => ({ render: vi.fn() })),
}))

vi.mock('../bootstrap', () => ({ bootstrapApp: mocks.bootstrapApp }))
vi.mock('../auth/msalInstance', () => ({ msalInstance: { initialize: mocks.initialize } }))
vi.mock('../App', () => ({ default: () => null }))
vi.mock('../components/ErrorBoundary', () => ({ default: ({ children }) => children }))
vi.mock('@azure/msal-react', () => ({ MsalProvider: ({ children }) => children }))
vi.mock('react-router-dom', () => ({ BrowserRouter: ({ children }) => children }))
vi.mock('react-dom/client', () => ({ createRoot: mocks.createRoot }))
vi.mock('bootstrap/dist/js/bootstrap.bundle.min.js', () => ({}))

describe('main', () => {
  beforeEach(() => {
    document.body.innerHTML = '<div id="root"></div>'
    mocks.bootstrapApp.mockClear()
    mocks.initialize.mockClear()
    mocks.createRoot.mockClear()
  })

  it('pasa root, initialize y render a bootstrapApp', async () => {
    await import('../main.jsx')

    expect(mocks.bootstrapApp).toHaveBeenCalledOnce()
    const opciones = mocks.bootstrapApp.mock.calls[0][0]
    expect(opciones.root).toBe(document.getElementById('root'))
    expect(typeof opciones.initialize).toBe('function')
    expect(typeof opciones.render).toBe('function')
  })
})
