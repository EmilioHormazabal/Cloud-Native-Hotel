package Hotel.reserva.client;

import Hotel.reserva.exception.BusinessRuleException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class UsuarioClient {

    private final RestClient client;
    private final String baseUrl;

    public UsuarioClient(RestClient.Builder builder,
            @Value("${hotel.microservicios.usuario.url}") String baseUrl) {
        this.client = builder.build();
        this.baseUrl = baseUrl;
    }

    public UsuarioMe obtenerActual(String token) {
        return consultar("/api/v1/usuario/me", token);
    }

    public UsuarioMe obtenerPorId(Integer id, String token) {
        return consultar("/api/v1/usuario/get/" + id, token);
    }

    private UsuarioMe consultar(String ruta, String token) {
        try {
            UsuarioMe usuario = client.get()
                    .uri(baseUrl + ruta)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .retrieve()
                    .body(UsuarioMe.class);
            if (usuario == null || usuario.id() == null) {
                throw new BusinessRuleException("RES-010", HttpStatus.SERVICE_UNAVAILABLE,
                        "No se pudo resolver el usuario del token");
            }
            return usuario;
        } catch (HttpClientErrorException.NotFound e) {
            throw new BusinessRuleException("RES-011", HttpStatus.BAD_REQUEST,
                    "El usuario indicado no existe", e);
        } catch (BusinessRuleException e) {
            throw e;
        } catch (RestClientException e) {
            throw new BusinessRuleException("RES-010", HttpStatus.SERVICE_UNAVAILABLE,
                    "El servicio de usuarios no esta disponible", e);
        }
    }
}
