package cl.induztek.tareas_service;

import cl.induztek.tareas_service.client.ProtocoloClient;
import cl.induztek.tareas_service.dto.ProtocoloDto;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProtocoloClientTest {

    @Mock
    private ExchangeFunction exchangeFunction;

    private ProtocoloClient client;

    @BeforeEach
    void prepararCliente() {
        client = new ProtocoloClient("http://protocolos");
        WebClient webClient = WebClient.builder().exchangeFunction(exchangeFunction).build();
        ReflectionTestUtils.setField(client, "webClient", webClient);
    }

    @Test
    void listarPorVisitaDevuelveLosProtocolos() {
        ClientResponse respuesta = ClientResponse.create(HttpStatus.OK)
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .body("[{\"id\":1,\"numero\":\"PT-1\",\"idEquipo\":10,\"estado\":\"REGISTRADO_TERRENO\"}]")
                .build();
        when(exchangeFunction.exchange(any(ClientRequest.class))).thenReturn(Mono.just(respuesta));

        List<ProtocoloDto> protocolos = client.listarPorVisita(7);

        assertEquals(1, protocolos.size());
        assertEquals(10, protocolos.get(0).idEquipo());
        assertEquals("REGISTRADO_TERRENO", protocolos.get(0).estado());
        ArgumentCaptor<ClientRequest> solicitud = ArgumentCaptor.forClass(ClientRequest.class);
        verify(exchangeFunction).exchange(solicitud.capture());
        assertEquals(HttpMethod.GET, solicitud.getValue().method());
        assertEquals(URI.create("/api/protocolos?visita=7"), solicitud.getValue().url());
    }

    @Test
    void listarPorVisitaSinDatosDevuelveListaVacia() {
        ClientResponse respuesta = ClientResponse.create(HttpStatus.OK)
                .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .body("[]")
                .build();
        when(exchangeFunction.exchange(any(ClientRequest.class))).thenReturn(Mono.just(respuesta));

        assertTrue(client.listarPorVisita(7).isEmpty());
        verify(exchangeFunction).exchange(any(ClientRequest.class));
    }

    @Test
    void listarPorVisitaFallaSiElServicioNoResponde() {
        WebClientRequestException errorRed = new WebClientRequestException(
                new IOException("sin conexión"),
                HttpMethod.GET,
                URI.create("http://protocolos/api/protocolos?visita=7"),
                new HttpHeaders()
        );
        when(exchangeFunction.exchange(any(ClientRequest.class))).thenReturn(Mono.error(errorRed));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> client.listarPorVisita(7));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, error.getStatusCode());
        verify(exchangeFunction).exchange(any(ClientRequest.class));
    }
}
