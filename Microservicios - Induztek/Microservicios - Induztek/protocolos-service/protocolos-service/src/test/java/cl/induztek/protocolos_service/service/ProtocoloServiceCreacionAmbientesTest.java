package cl.induztek.protocolos_service.service;

import cl.induztek.protocolos_service.dto.AmbientesRequest;
import cl.induztek.protocolos_service.dto.ProtocoloRequest;
import cl.induztek.protocolos_service.dto.ProtocoloResponse;
import cl.induztek.protocolos_service.dto.PruebaRequest;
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

import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProtocoloServiceCreacionAmbientesTest {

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
    private ArgumentCaptor<Protocolo> protocoloCaptor;
    @Captor
    private ArgumentCaptor<HistorialEstado> historialCaptor;
    @InjectMocks
    private ProtocoloService protocoloService;

    @Test
    void crearValidaVisitaEquipoYUsuario() {
        ResponseStatusException sinVisita = assertBadRequest(() -> protocoloService.crear(
                new ProtocoloRequest(null, 2, 3, 20.0, 50.0, "")));
        assertTrue(sinVisita.getReason().contains("visita"));

        ResponseStatusException sinEquipo = assertBadRequest(() -> protocoloService.crear(
                new ProtocoloRequest(4, null, 3, 20.0, 50.0, "")));
        assertTrue(sinEquipo.getReason().contains("equipo"));

        ResponseStatusException sinUsuario = assertBadRequest(() -> protocoloService.crear(
                new ProtocoloRequest(4, 2, null, 20.0, 50.0, "")));
        assertTrue(sinUsuario.getReason().contains("usuario"));

        verifyNoInteractions(protocoloRepository, historialRepository);
    }

    @Test
    void crearRechazaUnProtocoloDuplicado() {
        when(protocoloRepository.findByIdVisitaAndIdEquipo(4, 2))
                .thenReturn(Optional.of(protocolo(1, "BORRADOR")));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> protocoloService.crear(new ProtocoloRequest(4, 2, 3, 20.0, 50.0, "")));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        assertTrue(error.getReason().contains("ya tiene un protocolo"));
        verify(protocoloRepository, never()).save(any());
        verify(historialRepository, never()).save(any());
    }

    @Test
    void crearSinObservacionesAsignaValoresPorDefecto() {
        prepararCreacionSinDuplicado();
        when(protocoloRepository.findFirstByNumeroStartingWithOrderByNumeroDesc(prefijo()))
                .thenReturn(Optional.empty());
        asignarIdAlGuardar(10);

        ProtocoloResponse respuesta = protocoloService.crear(
                new ProtocoloRequest(4, 2, 3, 21.5, 40.0, null));

        assertEquals(10, respuesta.id());
        assertEquals(prefijo() + "401", respuesta.numero());
        assertEquals(4, respuesta.idVisita());
        assertEquals(2, respuesta.idEquipo());
        assertEquals(3, respuesta.idUsuarioRegistra());
        assertEquals(Double.valueOf(21.5), respuesta.temperaturaC());
        assertEquals(Double.valueOf(40.0), respuesta.humedadPct());
        assertEquals("BORRADOR", respuesta.estado());
        assertEquals("", respuesta.observaciones());
        assertFechaHora(respuesta.fechaHoraPrueba());

        verify(protocoloRepository).save(protocoloCaptor.capture());
        assertEquals("BORRADOR", protocoloCaptor.getValue().getEstado());
        assertEquals("", protocoloCaptor.getValue().getObservaciones());
        verify(historialRepository).save(historialCaptor.capture());
        HistorialEstado paso = historialCaptor.getValue();
        assertEquals(10, paso.getIdProtocolo());
        assertNull(paso.getEstadoAnterior());
        assertEquals("BORRADOR", paso.getEstadoNuevo());
        assertEquals(3, paso.getIdUsuario());
        assertEquals("", paso.getMotivo());
        assertFechaHora(paso.getFechaHora());
    }

    @Test
    void crearIncrementaElCorrelativoDelUltimoNumero() {
        prepararCreacionSinDuplicado();
        when(protocoloRepository.findFirstByNumeroStartingWithOrderByNumeroDesc(prefijo()))
                .thenReturn(Optional.of(Protocolo.builder().numero(prefijo() + "407").build()));
        asignarIdAlGuardar(11);

        ProtocoloResponse respuesta = protocoloService.crear(
                new ProtocoloRequest(4, 2, 3, null, null, "Control inicial"));

        assertEquals(prefijo() + "408", respuesta.numero());
        assertEquals("Control inicial", respuesta.observaciones());
        assertNull(respuesta.temperaturaC());
        assertNull(respuesta.humedadPct());
    }

    @Test
    void crearRecuperaElCorrelativoCuandoElUltimoNumeroEsInvalido() {
        prepararCreacionSinDuplicado();
        when(protocoloRepository.findFirstByNumeroStartingWithOrderByNumeroDesc(prefijo()))
                .thenReturn(Optional.of(Protocolo.builder().numero(prefijo() + "NO-NUMERO").build()));
        asignarIdAlGuardar(12);

        ProtocoloResponse respuesta = protocoloService.crear(
                new ProtocoloRequest(4, 2, 3, 20.0, 50.0, ""));

        assertEquals(prefijo() + "401", respuesta.numero());
    }

    @Test
    void actualizarAmbientesEnBorradorConservaLosDatosEnviados() {
        Protocolo protocolo = protocolo(1, "BORRADOR");
        when(protocoloRepository.findById(1)).thenReturn(Optional.of(protocolo));

        ProtocoloResponse respuesta = protocoloService.actualizarAmbientes(
                1, new AmbientesRequest(25.0, 60.0, "Nuevas condiciones"));

        assertEquals(Double.valueOf(25.0), respuesta.temperaturaC());
        assertEquals(Double.valueOf(60.0), respuesta.humedadPct());
        assertEquals("Nuevas condiciones", respuesta.observaciones());
        verify(protocoloRepository).save(protocolo);
    }

    @Test
    void actualizarAmbientesEnObservadoNoReemplazaObservacionesNulas() {
        Protocolo protocolo = protocolo(2, "OBSERVADO");
        when(protocoloRepository.findById(2)).thenReturn(Optional.of(protocolo));

        ProtocoloResponse respuesta = protocoloService.actualizarAmbientes(
                2, new AmbientesRequest(null, null, null));

        assertNull(respuesta.temperaturaC());
        assertNull(respuesta.humedadPct());
        assertEquals("Observaciones", respuesta.observaciones());
        verify(protocoloRepository).save(protocolo);
    }

    @Test
    void actualizarAmbientesYGuardarPruebaRechazanEstadosNoEditables() {
        Protocolo registrado = protocolo(1, "REGISTRADO_TERRENO");
        Protocolo formalizado = protocolo(1, "FORMALIZADO");
        Protocolo anulado = protocolo(1, "ANULADO");
        when(protocoloRepository.findById(1)).thenReturn(
                Optional.of(registrado), Optional.of(registrado),
                Optional.of(formalizado), Optional.of(formalizado),
                Optional.of(anulado), Optional.of(anulado)
        );

        ResponseStatusException registradoAmbiente = assertConflicto(() -> protocoloService.actualizarAmbientes(
                1, new AmbientesRequest(20.0, 50.0, "")));
        assertTrue(registradoAmbiente.getReason().contains("registrado en esta visita"));
        ResponseStatusException registradoPrueba = assertConflicto(() -> protocoloService.guardarPrueba(
                1, solicitudPrueba()));
        assertTrue(registradoPrueba.getReason().contains("registrado en esta visita"));

        ResponseStatusException formalizadoAmbiente = assertConflicto(() -> protocoloService.actualizarAmbientes(
                1, new AmbientesRequest(20.0, 50.0, "")));
        assertTrue(formalizadoAmbiente.getReason().contains("formalizado"));
        ResponseStatusException formalizadoPrueba = assertConflicto(() -> protocoloService.guardarPrueba(
                1, solicitudPrueba()));
        assertTrue(formalizadoPrueba.getReason().contains("formalizado"));

        ResponseStatusException anuladoAmbiente = assertConflicto(() -> protocoloService.actualizarAmbientes(
                1, new AmbientesRequest(20.0, 50.0, "")));
        assertTrue(anuladoAmbiente.getReason().contains("anulado"));
        ResponseStatusException anuladoPrueba = assertConflicto(() -> protocoloService.guardarPrueba(
                1, solicitudPrueba()));
        assertTrue(anuladoPrueba.getReason().contains("anulado"));

        verify(protocoloRepository, never()).save(any());
        verifyNoInteractions(pruebaRepository, medicionRepository, tipoPruebaRepository);
    }

    @Test
    void crearPropagaUnErrorAlGuardar() {
        prepararCreacionSinDuplicado();
        when(protocoloRepository.findFirstByNumeroStartingWithOrderByNumeroDesc(prefijo()))
                .thenReturn(Optional.empty());
        IllegalStateException fallo = new IllegalStateException("No se pudo guardar");
        when(protocoloRepository.save(any(Protocolo.class))).thenThrow(fallo);

        assertSame(fallo, assertThrows(IllegalStateException.class,
                () -> protocoloService.crear(new ProtocoloRequest(4, 2, 3, 20.0, 50.0, ""))));
        verifyNoInteractions(historialRepository);
    }

    private void prepararCreacionSinDuplicado() {
        when(protocoloRepository.findByIdVisitaAndIdEquipo(4, 2)).thenReturn(Optional.empty());
    }

    private void asignarIdAlGuardar(Integer id) {
        when(protocoloRepository.save(any(Protocolo.class))).thenAnswer(invocacion -> {
            Protocolo protocolo = invocacion.getArgument(0);
            protocolo.setId(id);
            return protocolo;
        });
    }

    private Protocolo protocolo(Integer id, String estado) {
        return Protocolo.builder()
                .id(id)
                .numero("PT-2026-" + id)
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

    private PruebaRequest solicitudPrueba() {
        return new PruebaRequest("TTR", "Unidad 1", true, "", 7, "APROBADO", "", Map.of());
    }

    private String prefijo() {
        return "PT-" + LocalDate.now().getYear() + "-";
    }

    private void assertFechaHora(String fechaHora) {
        assertNotNull(fechaHora);
        assertTrue(fechaHora.matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}"));
    }

    private ResponseStatusException assertBadRequest(Runnable accion) {
        ResponseStatusException error = assertThrows(ResponseStatusException.class, accion::run);
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        return error;
    }

    private ResponseStatusException assertConflicto(Runnable accion) {
        ResponseStatusException error = assertThrows(ResponseStatusException.class, accion::run);
        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        return error;
    }
}
