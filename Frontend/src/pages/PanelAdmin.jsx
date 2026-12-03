import { useEffect, useState } from 'react'
import FormularioServicios from '../components/FormularioServicios'
import TarjetaServicios from '../components/TarjetaServicios'
import { listarServicios } from '../services/servicioService'
import { listarReservasAdmin } from '../services/reservaService'
import { formatearPrecio } from '../utils/format'

const PAGE_SIZE = 10

function PanelAdmin() {

    const [showFormulario, setShowFormulario] = useState(false)
    const [servicios, setServicios] = useState([])
    const [error, setError] = useState(null)
    const [reservas, setReservas] = useState([])
    const [errorReservas, setErrorReservas] = useState(null)
    const [pagina, setPagina] = useState(0)

    useEffect(()=>{
        const cargarServicios = async() => {
            try {
                setServicios(await listarServicios())
            } catch (e) {
                setError(e?.response?.data?.message || e.message)
            }
        }
        void cargarServicios()
    },[showFormulario])

    useEffect(()=>{
        const cargarReservas = async() => {
            try {
                const datos = await listarReservasAdmin()
                setReservas(Array.isArray(datos) ? datos : [])
                setPagina(0)
                setErrorReservas(null)
            } catch (e) {
                setErrorReservas(e?.response?.data?.message || e.message)
            }
        }
        void cargarReservas()
    },[])

    const totalPaginas = Math.max(1, Math.ceil(reservas.length / PAGE_SIZE))
    const visibles = reservas.slice(pagina * PAGE_SIZE, (pagina + 1) * PAGE_SIZE)

    return(
        <section className="gh-page">
            <header className="gh-page-head">
                <div>
                    <p className="gh-eyebrow">Administración</p>
                    <h1>Panel admin</h1>
                    <p>Gestione el catálogo de servicios y revise las reservas.</p>
                </div>
                <button className="gh-btn gh-btn-primary" onClick={()=>setShowFormulario(true)}>Registrar servicio</button>
            </header>
            {error && <p className="gh-error">No se pudieron cargar los servicios: {error}</p>}
            <div className="gh-section-head">
                <h2>Servicios publicados</h2>
                <span className="gh-badge gh-badge-neutral">{servicios.length} activos</span>
            </div>
            <div className="gh-grid">
                {servicios.map((s)=>(
                    <TarjetaServicios servicio={s} key={s.id} admin/>
                ))}
            </div>

            <div className="gh-section-head">
                <h2>Reservas</h2>
                <span className="gh-badge gh-badge-neutral">{reservas.length} registradas</span>
            </div>
            {errorReservas && <p className="gh-error">No se pudieron cargar las reservas: {errorReservas}</p>}
            {!errorReservas && reservas.length === 0 && <p className="gh-empty">No hay reservas registradas.</p>}
            {reservas.length > 0 && (
                <>
                    <div className="gh-table-wrap">
                        <table className="gh-table">
                            <thead>
                                <tr>
                                    <th>#</th>
                                    <th>Usuario</th>
                                    <th>Desde</th>
                                    <th>Hasta</th>
                                    <th>Noches</th>
                                    <th>Tipo</th>
                                    <th>Personas</th>
                                    <th>Total</th>
                                    <th>Estado</th>
                                </tr>
                            </thead>
                            <tbody>
                                {visibles.map((r)=>(
                                    <tr key={r.id}>
                                        <td>{r.id}</td>
                                        <td>{r.idUsuario}</td>
                                        <td>{r.fechaReserva}</td>
                                        <td>{r.fechaTermino}</td>
                                        <td>{r.noches ?? '—'}</td>
                                        <td>{r.tipoReserva}</td>
                                        <td>{r.cantidadPersonas}</td>
                                        <td>${formatearPrecio(r.valorFinal)}</td>
                                        <td>
                                            <span className={`gh-badge ${r.estadoPago === 'CONFIRMADO' ? '' : 'gh-badge-pending'}`}>
                                                {r.estadoPago || 'PENDIENTE'}
                                            </span>
                                        </td>
                                    </tr>
                                ))}
                            </tbody>
                        </table>
                    </div>
                    <div className="gh-pagination">
                        <button className="gh-btn gh-btn-secondary gh-btn-small"
                            onClick={()=>setPagina((p)=>Math.max(0, p - 1))}
                            disabled={pagina === 0}>Anterior</button>
                        <span>Pagina {pagina + 1} de {totalPaginas}</span>
                        <button className="gh-btn gh-btn-secondary gh-btn-small"
                            onClick={()=>setPagina((p)=>Math.min(totalPaginas - 1, p + 1))}
                            disabled={pagina >= totalPaginas - 1}>Siguiente</button>
                    </div>
                </>
            )}

            {showFormulario && <FormularioServicios show={setShowFormulario}/>}
        </section>
    )
}

export default PanelAdmin
