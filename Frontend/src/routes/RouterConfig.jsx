import { Routes, Route } from 'react-router-dom'
import Inicio from '../pages/Inicio'
import Login from '../pages/Login'
import MiCuenta from '../pages/MiCuenta'
import Servicios from '../pages/Servicios'
import ServiciosDetalle from '../pages/ServiciosDetalle'
import Reservas from '../pages/Reservas'
import ReservasDetalle from '../pages/ReservasDetalle'
import Reservar from '../pages/Reservar'
import PanelAdmin from '../pages/PanelAdmin'
import Mensajeria from '../pages/Mensajeria'
import NoEncontrado from '../pages/NoEncontrado'
import RequireAuth from '../auth/RequireAuth'

const RouterConfig = () => (
    <Routes>
        <Route path="/" element={<Inicio/>}/>
        <Route path="/login" element={<Login/>}/>
        <Route path="/mi_cuenta" element={<RequireAuth><MiCuenta/></RequireAuth>}/>
        <Route path="/servicios" element={<RequireAuth><Servicios/></RequireAuth>}/>
        <Route path="/servicios/detalle" element={<RequireAuth><ServiciosDetalle/></RequireAuth>}/>
        <Route path="/mis_reservas" element={<RequireAuth><Reservas/></RequireAuth>}/>
        <Route path="/mis_reservas/detalle" element={<RequireAuth><ReservasDetalle/></RequireAuth>}/>
        <Route path="/reservar" element={<RequireAuth><Reservar/></RequireAuth>}/>
        <Route path="/PanelAdministradores" element={<RequireAuth roles={['Admin']}><PanelAdmin/></RequireAuth>}/>
        <Route path="/mensajeria" element={<RequireAuth roles={['Admin']}><Mensajeria/></RequireAuth>}/>
        <Route path="*" element={<NoEncontrado/>}/>
    </Routes>
)

export default RouterConfig
