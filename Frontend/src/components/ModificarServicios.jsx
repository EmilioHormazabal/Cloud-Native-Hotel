import { useEffect, useState } from 'react'
import { obtenerServicio, modificarServicio } from '../services/servicioService'
import { normalizarId } from '../utils/id'
import CamposServicio from './CamposServicio'

function ModificarServicios({ show }) {

    const [t_servicio, setT_servicio]       = useState("")
    const [precio, setPrecio]               = useState(0)
    const [n_habitacion, setN_habitacion]   = useState(0)
    const [capacidad, setCapacidad]         = useState(0)
    const [disponible, setDisponible]       = useState(true)
    const [nivel_s, setNivel_s]             = useState("")
    const [nombre, setNombre]               = useState("")
    const [desc, setDesc]                   = useState("")

    const guardarModificacion = async() => {
        if(precio>0&&capacidad>0&&n_habitacion>=0&&t_servicio!==""&&nivel_s!==""){
            const id = normalizarId(localStorage.getItem("ID_S"))
            if (id === null) {
                alert("No se indicó un servicio válido")
                return
            }
            const servicio = {
                tipoServicio: t_servicio,
                precio: precio,
                numHabitacion: n_habitacion,
                capacidad: capacidad,
                disponible: disponible,
                nivelServicio: nivel_s,
                nombre: nombre,
                descripcion: desc
            }
            try {
                await modificarServicio(id, servicio)
                show(false)
            } catch {
                alert("No se pudo modificar el servicio")
            }
        }else{
            alert("Precio y capacidad deben ser mayores a 0, y tipo/nivel de servicio son obligatorios")
        }
    }

    const cerrarFormulario = () => {
        show(false)
    }

    useEffect(()=>{
        const cargarServicio = async() => {
            const id = normalizarId(localStorage.getItem("ID_S"))
            if (id === null) {
                alert("No se indicó un servicio válido")
                return
            }
            try {
                const res = await obtenerServicio(id)
                setT_servicio(res.tipoServicio)
                setPrecio(res.precio)
                setN_habitacion(res.numHabitacion)
                setCapacidad(res.capacidad)
                setDisponible(res.disponible)
                setNivel_s(res.nivelServicio)
                setNombre(res.nombre)
                setDesc(res.descripcion)
            } catch {
                alert("No se pudo cargar el servicio")
            }
        }
        void cargarServicio()
    },[])

    return(
        <section className="gh-modal-backdrop">
            <form className="gh-modal" onSubmit={(e)=>{e.preventDefault(); void guardarModificacion()}}>
                <p className="gh-eyebrow">Editar servicio</p>
                <h2>Modificar servicio</h2>
                <CamposServicio
                    nHabitacion={n_habitacion} onNHabitacion={setN_habitacion}
                    tipoServicio={t_servicio} onTipoServicio={setT_servicio}
                    nivelServicio={nivel_s} onNivelServicio={setNivel_s}
                    nombre={nombre} onNombre={setNombre}
                    descripcion={desc} onDescripcion={setDesc}
                    precio={precio} onPrecio={setPrecio}
                    capacidad={capacidad} onCapacidad={setCapacidad}
                    disponible={disponible} onDisponible={setDisponible}
                />
                <div className="gh-form-actions">
                    <button className="gh-btn gh-btn-primary" type="submit">Modificar</button>
                    <button className="gh-btn gh-btn-secondary" type="button" onClick={cerrarFormulario}>Cerrar</button>
                </div>
            </form>
        </section>
    )
}

export default ModificarServicios
