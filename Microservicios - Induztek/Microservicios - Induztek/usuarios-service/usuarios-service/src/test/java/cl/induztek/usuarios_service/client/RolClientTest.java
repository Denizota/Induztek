package cl.induztek.usuarios_service.client;

import cl.induztek.usuarios_service.dto.RolDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.io.IOException;
import java.net.URI;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RolClientTest {

    @Mock
    private ExchangeFunction exchangeFunction;

    private RolClient client;

    @BeforeEach
    void prepararCliente() {
        client = new RolClient("http://roles");
        WebClient webClient = WebClient.builder().exchangeFunction(exchangeFunction).build();
        ReflectionTestUtils.setField(client, "webClient", webClient);
    }

    @Test
    void listarDevuelveLosRolesYConsultaLaRuta() {
        ClientResponse respuesta = ClientResponse.create(HttpStatus.OK)
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .body("[{\"id\":1,\"codigo\":\"ADMIN\",\"nombre\":\"Administrador\"},"
                        + "{\"id\":4,\"codigo\":\"CLIENTE\",\"nombre\":\"Cliente\"}]")
                .build();
        when(exchangeFunction.exchange(any(ClientRequest.class))).thenReturn(Mono.just(respuesta));

        List<RolDto> roles = client.listar();

        assertEquals(2, roles.size());
        assertEquals("ADMIN", roles.get(0).codigo());
        assertEquals("Cliente", roles.get(1).nombre());
        ArgumentCaptor<ClientRequest> solicitud = ArgumentCaptor.forClass(ClientRequest.class);
        verify(exchangeFunction).exchange(solicitud.capture());
        assertEquals(HttpMethod.GET, solicitud.getValue().method());
        assertEquals(URI.create("/api/roles"), solicitud.getValue().url());
    }

    @Test
    void listarSinDatosDevuelveUnaListaVacia() {
        ClientResponse respuesta = ClientResponse.create(HttpStatus.OK)
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .body("[]")
                .build();
        when(exchangeFunction.exchange(any(ClientRequest.class))).thenReturn(Mono.just(respuesta));

        assertTrue(client.listar().isEmpty());
        verify(exchangeFunction).exchange(any(ClientRequest.class));
    }

    @Test
    void listarFallaSiElServicioNoResponde() {
        WebClientRequestException errorRed = new WebClientRequestException(
                new IOException("sin conexión"),
                HttpMethod.GET,
                URI.create("http://roles/api/roles"),
                new HttpHeaders()
        );
        when(exchangeFunction.exchange(any(ClientRequest.class))).thenReturn(Mono.error(errorRed));

        ResponseStatusException error = assertThrows(ResponseStatusException.class, client::listar);

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, error.getStatusCode());
        verify(exchangeFunction).exchange(any(ClientRequest.class));
    }

    @Test
    void obtenerDevuelveElRolYConsultaLaRuta() {
        ClientResponse respuesta = ClientResponse.create(HttpStatus.OK)
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .body("{\"id\":4,\"codigo\":\"CLIENTE\",\"nombre\":\"Cliente\"}")
                .build();
        when(exchangeFunction.exchange(any(ClientRequest.class))).thenReturn(Mono.just(respuesta));

        RolDto rol = client.obtener(4);

        assertEquals(4, rol.id());
        assertEquals("CLIENTE", rol.codigo());
        assertEquals("Cliente", rol.nombre());
        ArgumentCaptor<ClientRequest> solicitud = ArgumentCaptor.forClass(ClientRequest.class);
        verify(exchangeFunction).exchange(solicitud.capture());
        assertEquals(HttpMethod.GET, solicitud.getValue().method());
        assertEquals(URI.create("/api/roles/4"), solicitud.getValue().url());
    }

    @Test
    void obtenerNoEncontradoDevuelveNull() {
        ClientResponse respuesta = ClientResponse.create(HttpStatus.NOT_FOUND)
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .body("{\"error\":\"no encontrado\"}")
                .build();
        when(exchangeFunction.exchange(any(ClientRequest.class))).thenReturn(Mono.just(respuesta));

        assertNull(client.obtener(99));
        verify(exchangeFunction).exchange(any(ClientRequest.class));
    }

    @Test
    void obtenerConJsonNuloDevuelveNull() {
        ClientResponse respuesta = ClientResponse.create(HttpStatus.OK)
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .body("null")
                .build();
        when(exchangeFunction.exchange(any(ClientRequest.class))).thenReturn(Mono.just(respuesta));

        assertNull(client.obtener(4));
        verify(exchangeFunction).exchange(any(ClientRequest.class));
    }

    @Test
    void obtenerFallaSiElServicioNoResponde() {
        WebClientRequestException errorRed = new WebClientRequestException(
                new IOException("sin conexión"),
                HttpMethod.GET,
                URI.create("http://roles/api/roles/4"),
                new HttpHeaders()
        );
        when(exchangeFunction.exchange(any(ClientRequest.class))).thenReturn(Mono.error(errorRed));

        ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> client.obtener(4));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, error.getStatusCode());
        verify(exchangeFunction).exchange(any(ClientRequest.class));
    }
}
