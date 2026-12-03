import { useMemo, useState } from 'react'
import { useNavigate, useSearchParams } from 'react-router-dom'
import { crearReservaSelf, listarDisponibles, pagarReservaSelf, cancelarReservaSelf } from '../services/reservaService'
import EventosReserva from '../components/EventosReserva'
import { formatearPrecio } from '../utils/format'

const METODOS = ['TARJETA', 'EFECTIVO', 'TRANSFERENCIA']

function fechaLocalISO(fecha) {
    const y = fecha.getFullYear()
    const m = String(fecha.getMonth() + 1).padStart(2, '0')
    const d = String(fecha.getDate()).padStart(2, '0')
    return `${y}-${m}-${d}`
}

function sumarDias(iso, dias) {
    const [y, m, d] = iso.split('-').map(Number)
    return fechaLocalISO(new Date(y, m - 1, d + dias))
}

function diasEntre(inicio, fin) {
    const [yi, mi, di] = inicio.split('-').map(Number)
    const [yf, mf, df] = fin.split('-').map(Number)
    return Math.round((Date.UTC(yf, mf - 1, df) - Date.UTC(yi, mi - 1, di)) / 86400000)
}

function hoyISO() {
    return fechaLocalISO(new Date())
}

function Reservar() {
    const [params, setParams] = useSearchParams()
    const navegar = useNavigate()
    const servicioPreseleccionado = Number(params.get('servicio')) || null
    const [fechaReserva, setFechaReserva] = useState('')
    const [fechaTermino, setFechaTermino] = useState('')
    const [cantidadPersonas, setCantidadPersonas] = useState(1)
    const [disponibles, setDisponibles] = useState([])
    const [buscando, setBuscando] = useState(false)
    const [buscado, setBuscado] = useState(false)
    const [error, setError] = useState(null)
    const [reserva, setReserva] = useState(null)
    const [metodoPago, setMetodoPago] = useState('TARJETA')
    const [pagando, setPagando] = useState(false)
    const [errorPago, setErrorPago] = useState(null)
    const [cancelando, setCancelando] = useState(false)
    const [errorCancelar, setErrorCancelar] = useState(null)
    const [cancelada, setCancelada] = useState(false)

    const noches = useMemo(() => {
        if (!fechaReserva || !fechaTermino) return 0
        return diasEntre(fechaReserva, fechaTermino)
    }, [fechaReserva, fechaTermino])

    const buscar = async (event) => {
        event.preventDefault()
        setError(null)
        setErrorPago(null)
        setReserva(null)
        setBuscado(true)
        if (!fechaReserva || !fechaTermino) {
            setError('Selecciona fecha de entrada y salida.')
            return
        }
        if (noches <= 0) {
            setError('La fecha de salida debe ser posterior a la de entrada.')
            return
        }
        if (noches > 30) {
            setError('La estadia no puede superar las 30 noches.')
            return
        }
        setBuscando(true)
        try {
            const datos = await listarDisponibles(fechaReserva, fechaTermino)
            const habitaciones = Array.isArray(datos) ? datos : []
            setDisponibles(servicioPreseleccionado
                ? habitaciones.filter((habitacion) => habitacion.id === servicioPreseleccionado)
                : habitaciones)
        } catch (e) {
            setDisponibles([])
            setError(e?.response?.data?.message || e.message)
        } finally {
            setBuscando(false)
        }
    }

    const reservar = async (servicio) => {
        setError(null)
        setErrorPago(null)
        try {
            const creada = await crearReservaSelf({
                idServicio: servicio.id,
                fechaReserva,
                fechaTermino,
                cantidadPersonas: Number(cantidadPersonas),
            })
            setReserva(creada)
        } catch (e) {
            setError(e?.response?.data?.message || e.message)
        }
    }

    const pagar = async () => {
        if (!reserva) return
        setPagando(true)
        setErrorPago(null)
        try {
            setReserva(await pagarReservaSelf(reserva.id, metodoPago))
        } catch (e) {
            setErrorPago(e?.response?.data?.message || e.message)
        } finally {
            setPagando(false)
        }
    }

    const cancelar = async () => {
        if (!reserva) return
        setCancelando(true)
        setErrorCancelar(null)
        try {
            await cancelarReservaSelf(reserva.id)
            setCancelada(true)
        } catch (e) {
            setErrorCancelar(e?.response?.data?.message || e.message)
        } finally {
            setCancelando(false)
        }
    }

    const reiniciar = () => {
        setParams({})
        setFechaReserva('')
        setFechaTermino('')
        setCantidadPersonas(1)
        setDisponibles([])
        setBuscado(false)
        setError(null)
        setReserva(null)
        setErrorPago(null)
        setMetodoPago('TARJETA')
        setErrorCancelar(null)
        setCancelada(false)
    }

    const strip = (servicio) => {
        const base = sumarDias(fechaReserva, -2)
        const inicio = base < hoyISO() ? hoyISO() : base
        const dias = Array.from({ length: 7 }, (_, indice) => sumarDias(inicio, indice))
        return (
            <div className="gh-strip" aria-label={`Disponibilidad de ${servicio.nombre}`}>
                {dias.map((dia) => {
                    const enRango = dia >= fechaReserva && dia < fechaTermino
                    return <span key={dia} className={`gh-strip-day${enRango ? ' gh-strip-on' : ''}`} title={dia} />
                })}
            </div>
        )
    }

    if (reserva) {
        return (
            <ResultadoReserva
                reserva={reserva}
                noches={noches}
                cancelada={cancelada}
                metodoPago={metodoPago}
                setMetodoPago={setMetodoPago}
                pagando={pagando}
                cancelando={cancelando}
                errorPago={errorPago}
                errorCancelar={errorCancelar}
                pagar={pagar}
                cancelar={cancelar}
                reiniciar={reiniciar}
            />
        )
    }

    return (
        <section className="gh-page">
            <header className="gh-page-head">
                <div>
                    <p className="gh-eyebrow">Reserva</p>
                    <h1>Reserva tu estadia</h1>
                    <p>Elige fechas y personas. Te mostramos las habitaciones disponibles.</p>
                </div>
            </header>
            <form className="gh-card" onSubmit={buscar}>
                <div className="gh-grid-tight">
                    <div className="gh-field">
                        <label htmlFor="fechaReserva">Entrada</label>
                        <input id="fechaReserva" type="date" min={hoyISO()} value={fechaReserva}
                            onChange={(e) => setFechaReserva(e.target.value)} required />
                    </div>
                    <div className="gh-field">
                        <label htmlFor="fechaTermino">Salida</label>
                        <input id="fechaTermino" type="date" min={fechaReserva ? sumarDias(fechaReserva, 1) : hoyISO()}
                            value={fechaTermino} onChange={(e) => setFechaTermino(e.target.value)} required />
                    </div>
                </div>
                <div className="gh-grid-tight">
                    <div className="gh-field">
                        <label htmlFor="cantidadPersonas">Personas</label>
                        <input id="cantidadPersonas" type="number" min="1" max="10" value={cantidadPersonas}
                            onChange={(e) => setCantidadPersonas(e.target.value)} required />
                    </div>
                    <div className="gh-field">
                        <span>Noches</span>
                        <strong>{noches > 0 ? noches : '—'}</strong>
                    </div>
                </div>
                {error && <p className="gh-error">{error}</p>}
                <div className="gh-card-actions">
                    <button className="gh-btn gh-btn-primary" type="submit" disabled={buscando}>
                        {buscando ? 'Buscando...' : 'Buscar habitaciones'}
                    </button>
                    <button className="gh-btn gh-btn-secondary" type="button" onClick={() => navegar('/servicios')}>Volver a servicios</button>
                </div>
            </form>
            {buscado && !buscando && !error && disponibles.length === 0 && (
                <p className="gh-empty">No hay habitaciones disponibles para esas fechas.</p>
            )}
            {disponibles.length > 0 && (
                <>
                    <div className="gh-section-head">
                        <h2>Habitaciones disponibles</h2>
                        <span className="gh-badge gh-badge-neutral">{noches} noche(s) · {cantidadPersonas} persona(s)</span>
                    </div>
                    <div className="gh-grid">
                        {disponibles.map((servicio) => (
                            <article className="gh-card" key={servicio.id}>
                                <span className="gh-tag">{servicio.tipoServicio || 'Habitacion'}</span>
                                <h2>{servicio.nombre}</h2>
                                <p>Capacidad: {servicio.capacidad} persona(s)</p>
                                <div className="gh-price">
                                    <strong>${formatearPrecio(servicio.precio)}</strong>
                                    <span>CLP / noche</span>
                                </div>
                                {strip(servicio)}
                                <p className="gh-strip-legend">Verde: tus fechas. Gris: sin datos.</p>
                                <div className="gh-detail-list">
                                    <div className="gh-detail-row"><span>Total estimado</span><strong>${formatearPrecio((servicio.precio || 0) * noches)}</strong></div>
                                </div>
                                <div className="gh-card-actions">
                                    <button className="gh-btn gh-btn-primary" onClick={() => reservar(servicio)}>Reservar</button>
                                </div>
                            </article>
                        ))}
                    </div>
                </>
            )}
        </section>
    )
}

function ResultadoReserva({
    reserva,
    noches,
    cancelada,
    metodoPago,
    setMetodoPago,
    pagando,
    cancelando,
    errorPago,
    errorCancelar,
    pagar,
    cancelar,
    reiniciar,
}) {
    const navegar = useNavigate()
    const confirmada = reserva.estadoPago === 'CONFIRMADO'
    const claveEventos = `${reserva.id}-${cancelada ? 'CANCELADA' : reserva.estadoPago}`

    if (cancelada) {
        return (
            <section className="gh-page">
                <header className="gh-page-head">
                    <div>
                        <p className="gh-eyebrow">Reserva</p>
                        <h1>Reserva cancelada</h1>
                        <p>La reserva #{reserva.id} fue cancelada y la habitacion quedo liberada.</p>
                    </div>
                </header>
                <article className="gh-card">
                    <div className="gh-card-actions">
                        <button className="gh-btn gh-btn-primary" onClick={reiniciar}>Reservar otra</button>
                        <button className="gh-btn gh-btn-secondary" onClick={() => navegar('/mis_reservas')}>Ver mis reservas</button>
                        <button className="gh-btn gh-btn-secondary" onClick={() => navegar('/servicios')}>Volver a servicios</button>
                    </div>
                </article>
                <EventosReserva key={claveEventos} reservaId={reserva.id} />
            </section>
        )
    }

    return (
        <section className="gh-page">
            <header className="gh-page-head">
                <div>
                    <p className="gh-eyebrow">Reserva</p>
                    <h1>{confirmada ? 'Reserva confirmada' : 'Reserva creada'}</h1>
                    <p>{confirmada ? 'Tu pago fue registrado.' : 'Puedes pagar ahora para confirmar tu estadia.'}</p>
                </div>
                <span className={`gh-badge ${confirmada ? '' : 'gh-badge-pending'}`}>{reserva.estadoPago || 'PENDIENTE'}</span>
            </header>
            <article className="gh-card">
                <div className="gh-detail-list">
                    <div className="gh-detail-row"><span>Reserva</span><strong>#{reserva.id}</strong></div>
                    <div className="gh-detail-row"><span>Habitacion</span><strong>{reserva.tipoReserva}</strong></div>
                    <div className="gh-detail-row"><span>Desde</span><strong>{reserva.fechaReserva}</strong></div>
                    <div className="gh-detail-row"><span>Hasta</span><strong>{reserva.fechaTermino}</strong></div>
                    <div className="gh-detail-row"><span>Noches</span><strong>{reserva.noches ?? noches}</strong></div>
                    <div className="gh-detail-row"><span>Total</span><strong>${formatearPrecio(reserva.valorFinal)}</strong></div>
                    {reserva.referenciaPago && <div className="gh-detail-row"><span>Referencia</span><strong>{reserva.referenciaPago}</strong></div>}
                </div>
                {!confirmada && (
                    <div className="gh-card-actions">
                        <div className="gh-field">
                            <label htmlFor="metodoPago">Metodo de pago</label>
                            <select id="metodoPago" value={metodoPago} onChange={(e) => setMetodoPago(e.target.value)}>
                                {METODOS.map((metodo) => <option key={metodo} value={metodo}>{metodo}</option>)}
                            </select>
                        </div>
                        <button className="gh-btn gh-btn-primary" onClick={pagar} disabled={pagando || cancelando}>
                            {pagando ? 'Pagando...' : 'Pagar ahora'}
                        </button>
                        <button className="gh-btn gh-btn-secondary" onClick={cancelar} disabled={cancelando || pagando}>
                            {cancelando ? 'Cancelando...' : 'Cancelar reserva'}
                        </button>
                    </div>
                )}
                {errorPago && <p className="gh-error">{errorPago}</p>}
                {errorCancelar && <p className="gh-error">{errorCancelar}</p>}
                <div className="gh-card-actions">
                    <button className="gh-btn gh-btn-secondary" onClick={() => navegar('/mis_reservas')}>Ver mis reservas</button>
                    <button className="gh-btn gh-btn-secondary" onClick={reiniciar}>Reservar otra</button>
                    <button className="gh-btn gh-btn-secondary" onClick={() => navegar('/servicios')}>Volver a servicios</button>
                </div>
            </article>
            <EventosReserva key={claveEventos} reservaId={reserva.id} />
        </section>
    )
}

export default Reservar
