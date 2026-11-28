package Hotel.reserva.client;

import Hotel.reserva.exception.BusinessRuleException;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class ServicioClient {

    private final RestClient client;
    private final String baseUrl;

    public ServicioClient(RestClient.Builder builder,
            @Value("${hotel.microservicios.servicio.url}") String baseUrl) {
        this.client = builder.build();
        this.baseUrl = baseUrl;
    }

    public ServicioInfo obtener(Integer id, String token) {
        try {
            ServicioInfo servicio = client.get()
                    .uri(baseUrl + "/api/v1/servicio/get/" + id)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .retrieve()
                    .body(ServicioInfo.class);
            if (servicio == null || servicio.id() == null) {
                throw new BusinessRuleException("RES-007", HttpStatus.NOT_FOUND,
                        "El servicio indicado no existe");
            }
            return servicio;
        } catch (HttpClientErrorException.NotFound e) {
            throw new BusinessRuleException("RES-007", HttpStatus.NOT_FOUND,
                    "El servicio indicado no existe", e);
        } catch (BusinessRuleException e) {
            throw e;
        } catch (RestClientException e) {
            throw new BusinessRuleException("RES-010", HttpStatus.SERVICE_UNAVAILABLE,
                    "El servicio de catalogo no esta disponible", e);
        }
    }

    public List<ServicioInfo> listar(String token) {
        try {
            ServicioInfo[] servicios = client.get()
                    .uri(baseUrl + "/api/v1/servicio/list")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                    .retrieve()
                    .body(ServicioInfo[].class);
            return servicios == null ? List.of() : List.of(servicios);
        } catch (RestClientException e) {
            throw new BusinessRuleException("RES-010", HttpStatus.SERVICE_UNAVAILABLE,
                    "El servicio de catalogo no esta disponible", e);
        }
    }
}
