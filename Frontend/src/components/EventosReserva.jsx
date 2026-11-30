import { useEffect, useState } from 'react'
import { listarEventosReserva } from '../services/reservaService'

const TIPOS = {
    RESERVA_CREADA: 'Reserva creada',
    PAGO_CONFIRMADO: 'Pago confirmado',
    RESERVA_CANCELADA: 'Reserva cancelada',
}

const ESTADOS = {
    PENDIENTE: 'Pendiente de publicar',
    ENVIADO: 'Publicado',
    FALLIDO: 'Reintentando',
    AGOTADO: 'No publicado',
}

const FORMATO_FECHA = new Intl.DateTimeFormat('es-CL', {
    timeZone: 'America/Santiago',
    dateStyle: 'short',
    timeStyle: 'medium',
})

function formatearFecha(valor) {
    if (!valor) return '—'
    const normalizado = /(?:Z|[+-]\d{2}:?\d{2})$/.test(valor) ? valor : `${valor}Z`
    const fecha = new Date(normalizado)
    return Number.isNaN(fecha.getTime()) ? valor : FORMATO_FECHA.format(fecha)
}

function EventosReserva({ reservaId }) {
    const [eventos, setEventos] = useState([])
    const [error, setError] = useState(null)

    useEffect(() => {
        if (!reservaId) return undefined
        let activo = true
        let timer

        const cargar = async () => {
            try {
                const datos = await listarEventosReserva(reservaId)
                if (!activo) return
                const lista = Array.isArray(datos) ? datos : []
                setEventos(lista)
                setError(null)
                if (lista.some((evento) => ['PENDIENTE', 'FALLIDO'].includes(evento.estado))) {
                    timer = setTimeout(() => {
                        void cargar()
                    }, 2000)
                }
            } catch (e) {
                if (activo) setError(e?.response?.data?.message || e.message)
            }
        }

        void cargar()
        return () => {
            activo = false
            if (timer) clearTimeout(timer)
        }
    }, [reservaId])

    return (
        <section className="gh-card gh-eventos" aria-label="Eventos de mi reserva">
            <div className="gh-section-head">
                <div>
                    <span className="gh-tag">Eventos</span>
                    <h2>Eventos de mi reserva</h2>
                </div>
                <span className="gh-badge gh-badge-neutral">Datos reales</span>
            </div>
            <p className="gh-empty">
                Seguimiento de los eventos generados por tus acciones y publicados en Kafka y RabbitMQ.
            </p>
            {error && <p className="gh-error">No se pudieron cargar los eventos: {error}</p>}
            {!error && eventos.length === 0 && (
                <p className="gh-empty">Aún no hay eventos registrados para esta reserva.</p>
            )}
            <div className="gh-timeline">
                {eventos.map((evento) => (
                    <article className="gh-timeline-item" key={evento.id}>
                        <div className="gh-timeline-head">
                            <strong>{TIPOS[evento.tipo] || evento.tipo}</strong>
                            <span className={`gh-badge ${evento.estado === 'ENVIADO' ? '' : 'gh-badge-pending'}`}>
                                {ESTADOS[evento.estado] || evento.estado}
                            </span>
                        </div>
                        <div className="gh-detail-list">
                            <div className="gh-detail-row"><span>Evento</span><strong>#{evento.id}</strong></div>
                            <div className="gh-detail-row"><span>Destino</span><strong>{evento.destino || '—'}</strong></div>
                            {evento.eventId && (
                                <div className="gh-detail-row"><span>ID Kafka</span><strong>{evento.eventId}</strong></div>
                            )}
                            <div className="gh-detail-row"><span>Creado</span><strong>{formatearFecha(evento.creadoEn)}</strong></div>
                            <div className="gh-detail-row"><span>Publicado</span><strong>{formatearFecha(evento.enviadoEn)}</strong></div>
                        </div>
                    </article>
                ))}
            </div>
        </section>
    )
}

export default EventosReserva
