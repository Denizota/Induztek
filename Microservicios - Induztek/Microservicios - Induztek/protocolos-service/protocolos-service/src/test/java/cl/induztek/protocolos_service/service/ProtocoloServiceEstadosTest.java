package cl.induztek.protocolos_service.service;

import cl.induztek.protocolos_service.dto.EstadoProtocoloRequest;
import cl.induztek.protocolos_service.dto.ProtocoloResponse;
import cl.induztek.protocolos_service.model.HistorialEstado;
import cl.induztek.protocolos_service.model.Protocolo;
import cl.induztek.protocolos_service.repository.HistorialEstadoRepository;
import cl.induztek.protocolos_service.repository.MedicionRepository;
import cl.induztek.protocolos_service.repository.ProtocoloRepository;
import cl.induztek.protocolos_service.repository.PruebaRepository;
import cl.induztek.protocolos_service.repository.TipoEquipoPruebaRepository;
import cl.induztek.protocolos_service.repository.TipoPruebaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProtocoloServiceEstadosTest {

    @Mock
    private ProtocoloRepository protocoloRepository;
    @Mock
    private PruebaRepository pruebaRepository;
    @Mock
    private MedicionRepository medicionRepository;
    @Mock
    private HistorialEstadoRepository historialRepository;
    @Mock
    private TipoPruebaRepository tipoPruebaRepository;
    @Mock
    private TipoEquipoPruebaRepository tipoEquipoPruebaRepository;
    @Captor
    private ArgumentCaptor<HistorialEstado> historialCaptor;
    @InjectMocks
    private ProtocoloService protocoloService;

    @Test
    void cambiarEstadoRechazaUnEstadoNuloOInvalido() {
        prepararCambio("BORRADOR");

        ResponseStatusException nulo = assertBadRequest(() -> protocoloService.cambiarEstado(
                1, new EstadoProtocoloRequest(null, 1, "")));
        assertEquals("El estado indicado no existe", nulo.getReason());

        ResponseStatusException invalido = assertBadRequest(() -> protocoloService.cambiarEstado(
                1, new EstadoProtocoloRequest("INEXISTENTE", 1, "")));
        assertEquals("El estado indicado no existe", invalido.getReason());

        verify(protocoloRepository, never()).save(any());
        verify(historialRepository, never()).save(any());
    }

    @Test
    void cambiarEstadoNoPermiteModificarUnProtocoloFormalizado() {
        prepararCambio("FORMALIZADO");

        ResponseStatusException error = assertBadRequest(() -> protocoloService.cambiarEstado(
                1, new EstadoProtocoloRequest("ANULADO", 1, "Duplicado")));

        assertEquals("Un protocolo formalizado no se modifica ni se anula.", error.getReason());
        verify(protocoloRepository, never()).save(any());
        verify(historialRepository, never()).save(any());
    }

    @Test
    void cambiarEstadoRechazaTransicionesInvalidasYSusNombres() {
        when(protocoloRepository.findById(1)).thenReturn(
                Optional.of(protocolo("BORRADOR")),
                Optional.of(protocolo("REGISTRADO_TERRENO")),
                Optional.of(protocolo("ANULADO")),
                Optional.of(protocolo("BORRADOR")),
                Optional.of(protocolo("ANULADO")),
                Optional.of(protocolo("DESCONOCIDO"))
        );

        assertTransicionInvalida(() -> protocoloService.cambiarEstado(
                1, new EstadoProtocoloRequest("OBSERVADO", 1, "Falla")), "Borrador", "Observado");
        assertTransicionInvalida(() -> protocoloService.cambiarEstado(
                1, new EstadoProtocoloRequest("BORRADOR", 1, "")), "Registrado en terreno", "Borrador");
        assertTransicionInvalida(() -> protocoloService.cambiarEstado(
                1, new EstadoProtocoloRequest("REGISTRADO_TERRENO", 1, "")), "Anulado", "Registrado en terreno");
        assertTransicionInvalida(() -> protocoloService.cambiarEstado(
                1, new EstadoProtocoloRequest("FORMALIZADO", 1, "")), "Borrador", "Formalizado");
        assertTransicionInvalida(() -> protocoloService.cambiarEstado(
                1, new EstadoProtocoloRequest("OBSERVADO", 1, "Falla")), "Anulado", "Observado");
        assertTransicionInvalida(() -> protocoloService.cambiarEstado(
                1, new EstadoProtocoloRequest("BORRADOR", 1, "")), "DESCONOCIDO", "Borrador");

        verify(protocoloRepository, never()).save(any());
        verify(historialRepository, never()).save(any());
    }

    @Test
    void observarExigeUnMotivo() {
        prepararCambio("REGISTRADO_TERRENO");

        ResponseStatusException error = assertBadRequest(() -> protocoloService.cambiarEstado(
                1, new EstadoProtocoloRequest("OBSERVADO", 1, "   ")));

        assertEquals("El observado requiere escribir un motivo.", error.getReason());
        verify(protocoloRepository, never()).save(any());
        verify(historialRepository, never()).save(any());
    }

    @Test
    void anularExigeUnMotivo() {
        prepararCambio("BORRADOR");

        ResponseStatusException error = assertBadRequest(() -> protocoloService.cambiarEstado(
                1, new EstadoProtocoloRequest("ANULADO", 1, null)));

        assertEquals("El anulado requiere escribir un motivo.", error.getReason());
        verify(protocoloRepository, never()).save(any());
        verify(historialRepository, never()).save(any());
    }

    @Test
    void cambiarEstadoExigeElUsuario() {
        prepararCambio("BORRADOR");

        ResponseStatusException error = assertBadRequest(() -> protocoloService.cambiarEstado(
                1, new EstadoProtocoloRequest("REGISTRADO_TERRENO", null, null)));

        assertEquals("Falta el usuario que hace el cambio", error.getReason());
        verify(protocoloRepository, never()).save(any());
        verify(historialRepository, never()).save(any());
    }

    @Test
    void registrarDesdeBorradorGuardaHistorialSinMotivo() {
        Protocolo protocolo = prepararCambio("BORRADOR");

        ProtocoloResponse respuesta = protocoloService.cambiarEstado(
                1, new EstadoProtocoloRequest("REGISTRADO_TERRENO", 5, null));

        assertEquals("REGISTRADO_TERRENO", respuesta.estado());
        assertEquals("REGISTRADO_TERRENO", protocolo.getEstado());
        verify(protocoloRepository).save(protocolo);
        assertHistorial("BORRADOR", "REGISTRADO_TERRENO", 5, "");
    }

    @Test
    void registrarDesdeObservadoConservaElMotivo() {
        Protocolo protocolo = prepararCambio("OBSERVADO");

        ProtocoloResponse respuesta = protocoloService.cambiarEstado(
                1, new EstadoProtocoloRequest("REGISTRADO_TERRENO", 6, "Corregido"));

        assertEquals("REGISTRADO_TERRENO", respuesta.estado());
        verify(protocoloRepository).save(protocolo);
        assertHistorial("OBSERVADO", "REGISTRADO_TERRENO", 6, "Corregido");
    }

    @Test
    void formalizarDesdeRegistradoGuardaElNuevoEstado() {
        Protocolo protocolo = prepararCambio("REGISTRADO_TERRENO");

        ProtocoloResponse respuesta = protocoloService.cambiarEstado(
                1, new EstadoProtocoloRequest("FORMALIZADO", 7, "Cierre"));

        assertEquals("FORMALIZADO", respuesta.estado());
        verify(protocoloRepository).save(protocolo);
        assertHistorial("REGISTRADO_TERRENO", "FORMALIZADO", 7, "Cierre");
    }

    @Test
    void observarDesdeRegistradoGuardaElMotivo() {
        Protocolo protocolo = prepararCambio("REGISTRADO_TERRENO");

        ProtocoloResponse respuesta = protocoloService.cambiarEstado(
                1, new EstadoProtocoloRequest("OBSERVADO", 8, "Falla de aislamiento"));

        assertEquals("OBSERVADO", respuesta.estado());
        verify(protocoloRepository).save(protocolo);
        assertHistorial("REGISTRADO_TERRENO", "OBSERVADO", 8, "Falla de aislamiento");
    }

    @Test
    void anularDesdeBorradorGuardaElMotivo() {
        Protocolo protocolo = prepararCambio("BORRADOR");

        ProtocoloResponse respuesta = protocoloService.cambiarEstado(
                1, new EstadoProtocoloRequest("ANULADO", 9, "Duplicado"));

        assertEquals("ANULADO", respuesta.estado());
        verify(protocoloRepository).save(protocolo);
        assertHistorial("BORRADOR", "ANULADO", 9, "Duplicado");
    }

    @Test
    void cambiarEstadoPropagaUnErrorAlGuardar() {
        prepararCambio("BORRADOR");
        IllegalStateException fallo = new IllegalStateException("No se pudo guardar");
        when(protocoloRepository.save(any(Protocolo.class))).thenThrow(fallo);

        assertSame(fallo, assertThrows(IllegalStateException.class,
                () -> protocoloService.cambiarEstado(
                        1, new EstadoProtocoloRequest("REGISTRADO_TERRENO", 5, ""))));
        verifyNoInteractions(historialRepository);
    }

    private Protocolo prepararCambio(String estado) {
        Protocolo protocolo = protocolo(estado);
        when(protocoloRepository.findById(1)).thenReturn(Optional.of(protocolo));
        return protocolo;
    }

    private Protocolo protocolo(String estado) {
        return Protocolo.builder()
                .id(1)
                .numero("PT-2026-1")
                .idVisita(4)
                .idEquipo(2)
                .idUsuarioRegistra(3)
                .fechaHoraPrueba("2026-11-24 10:00")
                .temperaturaC(20.0)
                .humedadPct(50.0)
                .estado(estado)
                .observaciones("Observaciones")
                .build();
    }

    private void assertHistorial(String anterior, String nuevo, Integer idUsuario, String motivo) {
        verify(historialRepository).save(historialCaptor.capture());
        HistorialEstado paso = historialCaptor.getValue();
        assertEquals(1, paso.getIdProtocolo());
        assertEquals(anterior, paso.getEstadoAnterior());
        assertEquals(nuevo, paso.getEstadoNuevo());
        assertEquals(idUsuario, paso.getIdUsuario());
        assertEquals(motivo, paso.getMotivo());
        assertNotNull(paso.getFechaHora());
        assertTrue(paso.getFechaHora().matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}"));
    }

    private void assertTransicionInvalida(Runnable accion, String anterior, String nuevo) {
        ResponseStatusException error = assertBadRequest(accion);
        assertEquals("La transición " + anterior + " → " + nuevo + " no existe.", error.getReason());
    }

    private ResponseStatusException assertBadRequest(Runnable accion) {
        ResponseStatusException error = assertThrows(ResponseStatusException.class, accion::run);
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        return error;
    }
}
