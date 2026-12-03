package Hotel.reserva.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import Hotel.reserva.dto.PagoRequest;
import Hotel.reserva.dto.ReservaCreateRequest;
import Hotel.reserva.dto.ReservaSelfRequest;
import Hotel.reserva.entity.Reserva;
import Hotel.reserva.exception.BusinessRuleException;
import Hotel.reserva.service.ReservaOperacionService;
import Hotel.reserva.service.ReservaService;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ReservaControllerTest {

    private static final String JSON_CODE = "$.code";
    @SuppressWarnings("java:S1075")
    private static final String PATH_LIST = "/api/v1/reserva/list";
    @SuppressWarnings("java:S1075")
    private static final String PATH_POST = "/api/v1/reserva/post";
    private static final String PATH_PAGO = "/api/v1/reserva/1/pago";
    private static final String ROLE_ADMIN = "ROLE_ADMIN";
    private static final String ROLE_CLIENTE = "ROLE_CLIENTE";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ReservaService ser;

    @MockitoBean
    private ReservaOperacionService ops;

    @Test
    void listSinTokenDevuelve401() throws Exception {
        mvc.perform(get(PATH_LIST))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath(JSON_CODE).value("AUTH-001"));
    }

    @Test
    void listConClienteDevuelve403() throws Exception {
        mvc.perform(get(PATH_LIST)
                .with(jwt().authorities(new SimpleGrantedAuthority(ROLE_CLIENTE))))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath(JSON_CODE).value("AUTH-003"));
    }

    @Test
    void listConAdminDevuelve200() throws Exception {
        when(ser.r_listar()).thenReturn(List.of());
        mvc.perform(get(PATH_LIST)
                .with(jwt().authorities(new SimpleGrantedAuthority(ROLE_ADMIN))))
            .andExpect(status().isOk());
    }

    @Test
    void deleteSinRolAdminDevuelve403() throws Exception {
        mvc.perform(delete("/api/v1/reserva/delete/1")
                .with(jwt().authorities(new SimpleGrantedAuthority(ROLE_CLIENTE))))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath(JSON_CODE).value("AUTH-003"));
    }

    @Test
    void deleteConRolAdminDevuelve200() throws Exception {
        when(ser.r_eliminar(1)).thenReturn(true);
        mvc.perform(delete("/api/v1/reserva/delete/1")
                .with(jwt().authorities(new SimpleGrantedAuthority(ROLE_ADMIN))))
            .andExpect(status().isOk());
    }

    @Test
    void rutaInexistenteDevuelve404() throws Exception {
        mvc.perform(get("/api/v1/reserva/no-existe")
                .with(jwt().authorities(new SimpleGrantedAuthority(ROLE_CLIENTE))))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath(JSON_CODE).value("SYS-002"));
    }

    @Test
    void metodoNoPermitidoDevuelve405() throws Exception {
        mvc.perform(post(PATH_LIST)
                .with(jwt().authorities(new SimpleGrantedAuthority(ROLE_ADMIN))))
            .andExpect(status().isMethodNotAllowed())
            .andExpect(jsonPath(JSON_CODE).value("SYS-003"));
    }

    @Test
    void postValidoDevuelve200() throws Exception {
        when(ops.crearAdmin(any(ReservaCreateRequest.class), any(), anyString())).thenReturn(new Reserva());
        mvc.perform(post(PATH_POST)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"idUsuario\":1,\"idServicio\":1,\"fechaReserva\":\"2026-12-01\",\"fechaTermino\":\"2026-12-02\",\"cantidadPersonas\":1}")
                .with(jwt().authorities(new SimpleGrantedAuthority(ROLE_ADMIN))))
            .andExpect(status().isOk());
    }

    @Test
    void postConIdempotencyKeyPropagaCabecera() throws Exception {
        when(ops.crearAdmin(any(ReservaCreateRequest.class), any(), anyString())).thenReturn(new Reserva());
        mvc.perform(post(PATH_POST)
                .header("Idempotency-Key", "demo-key")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"idUsuario\":1,\"idServicio\":1,\"fechaReserva\":\"2026-12-01\",\"fechaTermino\":\"2026-12-02\",\"cantidadPersonas\":1}")
                .with(jwt().authorities(new SimpleGrantedAuthority(ROLE_ADMIN))))
            .andExpect(status().isOk());

        verify(ops).crearAdmin(any(ReservaCreateRequest.class), eq("demo-key"), anyString());
    }

    @Test
    void postInvalidoDevuelve400Valid001() throws Exception {
        mvc.perform(post(PATH_POST)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}")
                .with(jwt().authorities(new SimpleGrantedAuthority(ROLE_ADMIN))))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath(JSON_CODE).value("VALID-001"));
    }

    @Test
    void postJsonMalformadoDevuelve400Valid002() throws Exception {
        mvc.perform(post(PATH_POST)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{roto")
                .with(jwt().authorities(new SimpleGrantedAuthority(ROLE_ADMIN))))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath(JSON_CODE).value("VALID-002"));
    }

    @Test
    void getIdInvalidoDevuelve400Valid002() throws Exception {
        mvc.perform(get("/api/v1/reserva/get/abc")
                .with(jwt().authorities(new SimpleGrantedAuthority(ROLE_CLIENTE))))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath(JSON_CODE).value("VALID-002"));
    }

    @Test
    void postSinIdUsuarioDevuelve400Valid001() throws Exception {
        mvc.perform(post(PATH_POST)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"idServicio\":1,\"fechaReserva\":\"2026-12-01\",\"fechaTermino\":\"2026-12-02\",\"cantidadPersonas\":2}")
                .with(jwt().authorities(new SimpleGrantedAuthority(ROLE_ADMIN))))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath(JSON_CODE).value("VALID-001"));
    }

    @Test
    void selfValidoDevuelve200() throws Exception {
        when(ops.crearSelf(any(ReservaSelfRequest.class), anyString())).thenReturn(new Reserva());
        mvc.perform(post("/api/v1/reserva/self")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"idServicio\":1,\"fechaReserva\":\"2026-12-01\",\"fechaTermino\":\"2026-12-03\",\"cantidadPersonas\":2}")
                .with(jwt().authorities(new SimpleGrantedAuthority(ROLE_CLIENTE))))
            .andExpect(status().isOk());
    }

    @Test
    void selfSinIdServicioDevuelve400() throws Exception {
        mvc.perform(post("/api/v1/reserva/self")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"fechaReserva\":\"2026-12-01\",\"fechaTermino\":\"2026-12-03\",\"cantidadPersonas\":2}")
                .with(jwt().authorities(new SimpleGrantedAuthority(ROLE_CLIENTE))))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath(JSON_CODE).value("VALID-001"));
    }

    @Test
    void disponiblesDevuelve200() throws Exception {
        when(ops.disponibles(any(), any(), anyString())).thenReturn(List.of());
        mvc.perform(get("/api/v1/reserva/disponibles")
                .param("fechaReserva", "2026-12-01")
                .param("fechaTermino", "2026-12-03")
                .with(jwt().authorities(new SimpleGrantedAuthority(ROLE_CLIENTE))))
            .andExpect(status().isOk());
    }

    @Test
    void getPropioDevuelve200() throws Exception {
        when(ops.recuperarPara(eq(1), anyString(), eq(false))).thenReturn(new Reserva());
        mvc.perform(get("/api/v1/reserva/get/1")
                .with(jwt().authorities(new SimpleGrantedAuthority(ROLE_CLIENTE))))
            .andExpect(status().isOk());
    }

    @Test
    void getAjenoDevuelve403() throws Exception {
        when(ops.recuperarPara(eq(2), anyString(), eq(false)))
                .thenThrow(new BusinessRuleException("AUTH-003", HttpStatus.FORBIDDEN, "No autorizado"));
        mvc.perform(get("/api/v1/reserva/get/2")
                .with(jwt().authorities(new SimpleGrantedAuthority(ROLE_CLIENTE))))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath(JSON_CODE).value("AUTH-003"));
    }

    @Test
    void eventosPropioDevuelve200() throws Exception {
        when(ops.eventosPara(eq(1), anyString(), eq(false))).thenReturn(List.of());
        mvc.perform(get("/api/v1/reserva/1/eventos")
                .with(jwt().authorities(new SimpleGrantedAuthority(ROLE_CLIENTE))))
            .andExpect(status().isOk());
    }

    @Test
    void pagoSinTokenDevuelve401() throws Exception {
        mvc.perform(put(PATH_PAGO)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"metodoPago\":\"TARJETA\"}"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath(JSON_CODE).value("AUTH-001"));
    }

    @Test
    void pagoConClienteDevuelve403() throws Exception {
        mvc.perform(put(PATH_PAGO)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"metodoPago\":\"TARJETA\"}")
                .with(jwt().authorities(new SimpleGrantedAuthority(ROLE_CLIENTE))))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath(JSON_CODE).value("AUTH-003"));
    }

    @Test
    void pagoConAdminValidoDevuelve200() throws Exception {
        when(ser.r_confirmarPago(eq(1), any(PagoRequest.class))).thenReturn(new Reserva());
        mvc.perform(put(PATH_PAGO)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"metodoPago\":\"TARJETA\"}")
                .with(jwt().authorities(new SimpleGrantedAuthority(ROLE_ADMIN))))
            .andExpect(status().isOk());
    }

    @Test
    void pagoSinMetodoDevuelve400Valid001() throws Exception {
        mvc.perform(put(PATH_PAGO)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}")
                .with(jwt().authorities(new SimpleGrantedAuthority(ROLE_ADMIN))))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath(JSON_CODE).value("VALID-001"));
    }

    @Test
    void pagoSelfValidoDevuelve200() throws Exception {
        when(ops.pagarSelf(eq(1), any(PagoRequest.class), anyString())).thenReturn(new Reserva());
        mvc.perform(put("/api/v1/reserva/1/pago/self")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"metodoPago\":\"TARJETA\"}")
                .with(jwt().authorities(new SimpleGrantedAuthority(ROLE_CLIENTE))))
            .andExpect(status().isOk());
    }

    @Test
    void pagoSelfSinMetodoDevuelve400() throws Exception {
        mvc.perform(put("/api/v1/reserva/1/pago/self")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}")
                .with(jwt().authorities(new SimpleGrantedAuthority(ROLE_CLIENTE))))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath(JSON_CODE).value("VALID-001"));
    }

    @Test
    void pagoSelfAjenoDevuelve403() throws Exception {
        when(ops.pagarSelf(eq(2), any(PagoRequest.class), anyString()))
                .thenThrow(new BusinessRuleException("AUTH-003", HttpStatus.FORBIDDEN, "No autorizado"));
        mvc.perform(put("/api/v1/reserva/2/pago/self")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"metodoPago\":\"TARJETA\"}")
                .with(jwt().authorities(new SimpleGrantedAuthority(ROLE_CLIENTE))))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath(JSON_CODE).value("AUTH-003"));
    }

    @Test
    void cancelarSelfValidoDevuelve200() throws Exception {
        when(ops.cancelarSelf(eq(1), anyString())).thenReturn(true);
        mvc.perform(delete("/api/v1/reserva/1/self")
                .with(jwt().authorities(new SimpleGrantedAuthority(ROLE_CLIENTE))))
            .andExpect(status().isOk());
    }

    @Test
    void cancelarSelfAjenoDevuelve403() throws Exception {
        when(ops.cancelarSelf(eq(2), anyString()))
                .thenThrow(new BusinessRuleException("AUTH-003", HttpStatus.FORBIDDEN, "No autorizado"));
        mvc.perform(delete("/api/v1/reserva/2/self")
                .with(jwt().authorities(new SimpleGrantedAuthority(ROLE_CLIENTE))))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath(JSON_CODE).value("AUTH-003"));
    }

    @Test
    void cancelarSelfConfirmadaDevuelve409() throws Exception {
        when(ops.cancelarSelf(eq(1), anyString()))
                .thenThrow(new BusinessRuleException("RES-013", HttpStatus.CONFLICT, "La reserva ya esta pagada"));
        mvc.perform(delete("/api/v1/reserva/1/self")
                .with(jwt().authorities(new SimpleGrantedAuthority(ROLE_CLIENTE))))
            .andExpect(status().isConflict())
            .andExpect(jsonPath(JSON_CODE).value("RES-013"));
    }

    @Test
    void listarPorUsuarioAjenoDevuelve403() throws Exception {
        when(ops.listarPara(eq(2), anyString(), eq(false)))
                .thenThrow(new BusinessRuleException("AUTH-003", HttpStatus.FORBIDDEN, "No autorizado"));
        mvc.perform(get("/api/v1/reserva/usuario/2")
                .with(jwt().authorities(new SimpleGrantedAuthority(ROLE_CLIENTE))))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath(JSON_CODE).value("AUTH-003"));
    }

    @Test
    void listarPorUsuarioPropioDevuelve200() throws Exception {
        when(ops.listarPara(eq(1), anyString(), eq(false))).thenReturn(List.of());
        mvc.perform(get("/api/v1/reserva/usuario/1")
                .with(jwt().authorities(new SimpleGrantedAuthority(ROLE_CLIENTE))))
            .andExpect(status().isOk());
    }
}
