import { useState } from 'react'
import { registrarServicio } from '../services/servicioService'
import CamposServicio from './CamposServicio'

function FormularioServicios({show}){

    const [t_servicio, setT_servicio]       = useState("")
    const [precio, setPrecio]               = useState(0)
    const [n_habitacion, setN_habitacion]   = useState(0)
    const [capacidad, setCapacidad]         = useState(0)
    const [disponible, setDisponible]       = useState(true)
    const [nivel_s, setNivel_s]             = useState("")
    const [nombre, setNombre]               = useState("")
    const [desc, setDesc]                   = useState("")

    const guardarServicio = async() => {
        if(precio>0&&capacidad>0&&n_habitacion>=0&&t_servicio!==""&&nivel_s!==""){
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
                await registrarServicio(servicio)
                show(false)
            } catch {
                alert("No se pudo registrar el servicio")
            }
        }else{
            alert("Precio y capacidad deben ser mayores a 0, y tipo/nivel de servicio son obligatorios")
        }
    }

    const cerrarFormulario = () => {
        show(false)
    }

    return(
        <section className="gh-modal-backdrop">
            <form className="gh-modal" onSubmit={(e)=>{e.preventDefault(); void guardarServicio()}}>
                <p className="gh-eyebrow">Nuevo servicio</p>
                <h2>Registrar servicio</h2>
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
                    <button className="gh-btn gh-btn-primary" type="submit">Registrar</button>
                    <button className="gh-btn gh-btn-secondary" type="button" onClick={cerrarFormulario}>Cerrar</button>
                </div>
            </form>
        </section>
    )
}

export default FormularioServicios
