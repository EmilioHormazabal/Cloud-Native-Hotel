export function mostrarErrorArranque(root, { onReload = () => window.location.reload() } = {}) {
  if (!root) {
    return
  }

  const seccion = document.createElement('section')
  seccion.className = 'gh-page'
  seccion.setAttribute('role', 'alert')

  const cabecera = document.createElement('header')
  cabecera.className = 'gh-page-head'

  const bloque = document.createElement('div')
  const eyebrow = document.createElement('p')
  eyebrow.className = 'gh-eyebrow'
  eyebrow.textContent = 'Sistema'

  const titulo = document.createElement('h1')
  titulo.textContent = 'No se pudo iniciar la aplicación'

  const mensaje = document.createElement('p')
  mensaje.textContent = 'Ocurrió un error al inicializar la sesión. Puede recargar la página para intentarlo de nuevo.'

  const detalle = document.createElement('p')
  detalle.className = 'gh-error'
  detalle.textContent = 'La aplicación no está disponible en este momento.'

  const boton = document.createElement('button')
  boton.className = 'gh-btn gh-btn-primary'
  boton.type = 'button'
  boton.textContent = 'Recargar'
  boton.addEventListener('click', onReload)

  bloque.append(eyebrow, titulo, mensaje)
  cabecera.append(bloque)
  seccion.append(cabecera, detalle, boton)
  root.replaceChildren(seccion)
}

export async function bootstrapApp({ root, initialize, render, onReload } = {}) {
  try {
    if (!root) {
      throw new Error('No se encontró el elemento raíz')
    }
    await initialize()
    render()
  } catch (error) {
    console.error('No se pudo iniciar la aplicación', error)
    mostrarErrorArranque(root ?? document.body, { onReload })
  }
}
