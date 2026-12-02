package Hotel.reserva.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "outbox_event", uniqueConstraints = @UniqueConstraint(columnNames = { "reserva_id", "tipo" }))
public class OutboxEvent {

    public static final String RESERVA_CREADA = "RESERVA_CREADA";
    public static final String PAGO_CONFIRMADO = "PAGO_CONFIRMADO";
    public static final String RESERVA_CANCELADA = "RESERVA_CANCELADA";
    public static final String PENDIENTE = "PENDIENTE";
    public static final String ENVIADO = "ENVIADO";
    public static final String FALLIDO = "FALLIDO";
    public static final String AGOTADO = "AGOTADO";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "reserva_id", nullable = false)
    private Integer reservaId;

    @Column(nullable = false, length = 30)
    private String tipo;

    @Column(nullable = false, length = 20)
    private String estado;

    @Column(nullable = false)
    private int intentos;

    @Column(name = "proximo_intento", nullable = false)
    private LocalDateTime proximoIntento;

    @Column(name = "creado_en", nullable = false)
    private LocalDateTime creadoEn;

    @Column(name = "enviado_en")
    private LocalDateTime enviadoEn;

    @Column(columnDefinition = "TEXT")
    private String payload;

    public OutboxEvent() {
    }

    public OutboxEvent(Long id, Integer reservaId, String tipo, String estado, int intentos,
            LocalDateTime proximoIntento, LocalDateTime creadoEn, LocalDateTime enviadoEn, String payload) {
        this.id = id;
        this.reservaId = reservaId;
        this.tipo = tipo;
        this.estado = estado;
        this.intentos = intentos;
        this.proximoIntento = proximoIntento;
        this.creadoEn = creadoEn;
        this.enviadoEn = enviadoEn;
        this.payload = payload;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Integer getReservaId() {
        return reservaId;
    }

    public void setReservaId(Integer reservaId) {
        this.reservaId = reservaId;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public int getIntentos() {
        return intentos;
    }

    public void setIntentos(int intentos) {
        this.intentos = intentos;
    }

    public LocalDateTime getProximoIntento() {
        return proximoIntento;
    }

    public void setProximoIntento(LocalDateTime proximoIntento) {
        this.proximoIntento = proximoIntento;
    }

    public LocalDateTime getCreadoEn() {
        return creadoEn;
    }

    public void setCreadoEn(LocalDateTime creadoEn) {
        this.creadoEn = creadoEn;
    }

    public LocalDateTime getEnviadoEn() {
        return enviadoEn;
    }

    public void setEnviadoEn(LocalDateTime enviadoEn) {
        this.enviadoEn = enviadoEn;
    }

    public String getPayload() {
        return payload;
    }

    public void setPayload(String payload) {
        this.payload = payload;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (!(o instanceof OutboxEvent))
            return false;
        OutboxEvent that = (OutboxEvent) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "OutboxEvent{id=" + id + ", reservaId=" + reservaId + ", tipo='" + tipo + '\''
                + ", estado='" + estado + '\'' + ", intentos=" + intentos + ", proximoIntento=" + proximoIntento
                + ", creadoEn=" + creadoEn + ", enviadoEn=" + enviadoEn + ", payload='" + payload + '\'' + '}';
    }
}
