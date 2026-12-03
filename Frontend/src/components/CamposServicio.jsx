function CamposServicio({
    nHabitacion, onNHabitacion,
    tipoServicio, onTipoServicio,
    nivelServicio, onNivelServicio,
    nombre, onNombre,
    descripcion, onDescripcion,
    precio, onPrecio,
    capacidad, onCapacidad,
    disponible, onDisponible,
}) {
    return(
        <>
            <div className="gh-field">
                <label htmlFor="n_habitacion">ID de servicio o habitación:</label>
                <input id="n_habitacion" type="number" required value={nHabitacion} onChange={(e)=>onNHabitacion(e.target.value)} />
            </div>
            <div className="gh-field">
                <label htmlFor="t_servicio">Tipo de servicio:</label>
                <select id="t_servicio" value={tipoServicio} onChange={(e)=>onTipoServicio(e.target.value)}>
                    <option value="" disabled>Seleccione tipo de servicio</option>
                    <option value="habitacion">Habitación</option>
                    <option value="comida">Comida</option>
                    <option value="recreativo">Recreativo</option>
                </select>
            </div>
            <div className="gh-field">
                <label htmlFor="nivel_s">Nivel del servicio:</label>
                <select id="nivel_s" value={nivelServicio} onChange={(e)=>onNivelServicio(e.target.value)}>
                    <option value="" disabled>Seleccione nivel de servicio</option>
                    <option value="invitado">Invitado</option>
                    <option value="miembro">Miembro</option>
                    <option value="VIP">VIP</option>
                </select>
            </div>
            <div className="gh-field">
                <label htmlFor="nombre">Nombre:</label>
                <input id="nombre" type="text" required maxLength={50} value={nombre} onChange={(e)=>onNombre(e.target.value)} />
            </div>
            <div className="gh-field">
                <label htmlFor="desc">Descripción:</label>
                <textarea id="desc" required maxLength={150} value={descripcion} onChange={(e)=>onDescripcion(e.target.value)} />
            </div>
            <div className="gh-grid-tight">
                <div className="gh-field">
                    <label htmlFor="precio">Precio:</label>
                    <input id="precio" type="number" required value={precio} onChange={(e)=>onPrecio(e.target.value)} />
                </div>
                <div className="gh-field">
                    <label htmlFor="capacidad">Capacidad servicio:</label>
                    <input id="capacidad" type="number" required value={capacidad} onChange={(e)=>onCapacidad(e.target.value)} />
                </div>
            </div>
            <label className="gh-check">
                <input id="disponible" type="checkbox" checked={disponible} onChange={(e)=>onDisponible(e.target.checked)} />
                <span>¿Está disponible?</span>
            </label>
        </>
    )
}

export default CamposServicio
