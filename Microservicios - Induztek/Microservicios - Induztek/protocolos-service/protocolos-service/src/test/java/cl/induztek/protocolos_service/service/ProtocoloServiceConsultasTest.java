package cl.induztek.protocolos_service.service;

import cl.induztek.protocolos_service.dto.AmbientesRequest;
import cl.induztek.protocolos_service.dto.EstadoProtocoloRequest;
import cl.induztek.protocolos_service.dto.HistorialResponse;
import cl.induztek.protocolos_service.dto.ProtocoloDetalleResponse;
import cl.induztek.protocolos_service.dto.ProtocoloResponse;
import cl.induztek.protocolos_service.dto.PruebaRequest;
import cl.induztek.protocolos_service.dto.PruebaResponse;
import cl.induztek.protocolos_service.model.HistorialEstado;
import cl.induztek.protocolos_service.model.Medicion;
import cl.induztek.protocolos_service.model.Protocolo;
import cl.induztek.protocolos_service.model.Prueba;
import cl.induztek.protocolos_service.model.TipoEquipoPrueba;
import cl.induztek.protocolos_service.model.TipoEquipoPruebaId;
import cl.induztek.protocolos_service.model.TipoPrueba;
import cl.induztek.protocolos_service.repository.HistorialEstadoRepository;
import cl.induztek.protocolos_service.repository.MedicionRepository;
import cl.induztek.protocolos_service.repository.ProtocoloRepository;
import cl.induztek.protocolos_service.repository.PruebaRepository;
import cl.induztek.protocolos_service.repository.TipoEquipoPruebaRepository;
import cl.induztek.protocolos_service.repository.TipoPruebaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProtocoloServiceConsultasTest {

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
    @InjectMocks
    private ProtocoloService protocoloService;

    @Test
    void listarTiposDevuelveLosTiposDisponibles() {
        List<TipoPrueba> tipos = List.of(tipo(1, "TTR"), tipo(2, "AISLACION"));
        when(tipoPruebaRepository.findAll()).thenReturn(tipos);

        assertEquals(tipos, protocoloService.listarTipos());
    }

    @Test
    void listarTiposDeEquipoIncluyeSoloTiposExistentes() {
        when(tipoEquipoPruebaRepository.findByIdIdTipoEquipo(2)).thenReturn(List.of(
                par(2, 1), par(2, 2), par(2, 99)
        ));
        when(tipoPruebaRepository.findById(1)).thenReturn(Optional.of(tipo(1, "TTR")));
        when(tipoPruebaRepository.findById(2)).thenReturn(Optional.of(tipo(2, "AISLACION")));
        when(tipoPruebaRepository.findById(99)).thenReturn(Optional.empty());

        List<TipoPrueba> respuesta = protocoloService.listarTiposDeEquipo(2);

        assertEquals(2, respuesta.size());
        assertEquals("TTR", respuesta.get(0).getCodigo());
        assertEquals("AISLACION", respuesta.get(1).getCodigo());
    }

    @Test
    void listarTiposDeEquipoSinRelacionesDevuelveListaVacia() {
        when(tipoEquipoPruebaRepository.findByIdIdTipoEquipo(3)).thenReturn(List.of());

        assertTrue(protocoloService.listarTiposDeEquipo(3).isEmpty());
    }

    @Test
    void listarPorVisitaTienePrioridadSobreEquipo() {
        Protocolo protocolo = protocolo(1, "BORRADOR");
        when(protocoloRepository.findByIdVisitaOrderByFechaHoraPruebaDesc(4))
                .thenReturn(List.of(protocolo));

        List<ProtocoloResponse> respuesta = protocoloService.listar(4, 2);

        assertEquals(1, respuesta.size());
        assertEquals(1, respuesta.get(0).id());
        verify(protocoloRepository, never()).findByIdEquipoOrderByFechaHoraPruebaDesc(any());
        verify(protocoloRepository, never()).findAllByOrderByFechaHoraPruebaDesc();
    }

    @Test
    void listarPorEquipoCuandoNoHayVisita() {
        when(protocoloRepository.findByIdEquipoOrderByFechaHoraPruebaDesc(2))
                .thenReturn(List.of(protocolo(2, "REGISTRADO_TERRENO")));

        List<ProtocoloResponse> respuesta = protocoloService.listar(null, 2);

        assertEquals(2, respuesta.get(0).id());
        assertEquals("REGISTRADO_TERRENO", respuesta.get(0).estado());
    }

    @Test
    void listarTodosMapeaLosProtocolos() {
        when(protocoloRepository.findAllByOrderByFechaHoraPruebaDesc()).thenReturn(List.of(
                protocolo(3, "OBSERVADO"), protocolo(4, "ANULADO")
        ));

        List<ProtocoloResponse> respuesta = protocoloService.listar(null, null);

        assertEquals(List.of(3, 4), respuesta.stream().map(ProtocoloResponse::id).toList());
        assertEquals("Observaciones", respuesta.get(0).observaciones());
    }

    @Test
    void obtenerDevuelveElProtocoloEncontrado() {
        when(protocoloRepository.findById(5)).thenReturn(Optional.of(protocolo(5, "BORRADOR")));

        ProtocoloResponse respuesta = protocoloService.obtener(5);

        assertEquals(new ProtocoloResponse(
                5, "PT-2026-5", 4, 2, 3, "2026-11-24 10:00",
                20.0, 50.0, "BORRADOR", "Observaciones"
        ), respuesta);
    }

    @Test
    void detalleMapeaPruebasMedicionesEHistorial() {
        when(protocoloRepository.findById(1)).thenReturn(Optional.of(protocolo(1, "BORRADOR")));
        Prueba primera = Prueba.builder()
                .id(10)
                .idProtocolo(1)
                .codigoTipoPrueba("TTR")
                .elemento("Unidad 1")
                .momento("UNICA")
                .realizada(true)
                .motivoNoRealizada("")
                .idInstrumento(7)
                .resultado("APROBADO")
                .comentario("Correcto")
                .build();
        Prueba segunda = Prueba.builder()
                .id(11)
                .idProtocolo(1)
                .codigoTipoPrueba("AISLACION")
                .elemento("Unidad 2")
                .momento("UNICA")
                .realizada(false)
                .motivoNoRealizada("Sin acceso")
                .resultado(null)
                .comentario("Pendiente")
                .build();
        when(pruebaRepository.findByIdProtocoloOrderByIdAsc(1)).thenReturn(List.of(primera, segunda));
        when(medicionRepository.findByIdPruebaOrderByIdAsc(10)).thenReturn(List.of(
                Medicion.builder().idPrueba(10).codigoParametro("tension").valor("12.5").build(),
                Medicion.builder().idPrueba(10).codigoParametro("corriente").valor("no numerico").build()
        ));
        when(medicionRepository.findByIdPruebaOrderByIdAsc(11)).thenReturn(List.of());
        HistorialEstado borrador = HistorialEstado.builder()
                .id(20).idProtocolo(1).estadoNuevo("BORRADOR").idUsuario(3)
                .fechaHora("2026-11-24 10:00").motivo("").build();
        HistorialEstado observado = HistorialEstado.builder()
                .id(21).idProtocolo(1).estadoAnterior("REGISTRADO_TERRENO")
                .estadoNuevo("OBSERVADO").idUsuario(8)
                .fechaHora("2026-11-24 11:00").motivo("Falla").build();
        when(historialRepository.findByIdProtocoloOrderByIdAsc(1)).thenReturn(List.of(borrador, observado));

        ProtocoloDetalleResponse respuesta = protocoloService.detalle(1);

        assertEquals(1, respuesta.protocolo().id());
        assertEquals(new PruebaResponse(
                10, "TTR", "Unidad 1", "UNICA", true, "", 7, "APROBADO", "Correcto",
                Map.of("tension", 12.5, "corriente", 0.0)
        ), respuesta.pruebas().get(0));
        assertEquals(new PruebaResponse(
                11, "AISLACION", "Unidad 2", "UNICA", false, "Sin acceso", null, null,
                "Pendiente", Map.of()
        ), respuesta.pruebas().get(1));
        assertEquals(List.of(
                new HistorialResponse(20, null, "BORRADOR", 3, "2026-11-24 10:00", ""),
                new HistorialResponse(21, "REGISTRADO_TERRENO", "OBSERVADO", 8,
                        "2026-11-24 11:00", "Falla")
        ), respuesta.historial());
    }

    @Test
    void detalleSinPruebasNiHistorialDevuelveListasVacias() {
        when(protocoloRepository.findById(6)).thenReturn(Optional.of(protocolo(6, "BORRADOR")));
        when(pruebaRepository.findByIdProtocoloOrderByIdAsc(6)).thenReturn(List.of());
        when(historialRepository.findByIdProtocoloOrderByIdAsc(6)).thenReturn(List.of());

        ProtocoloDetalleResponse respuesta = protocoloService.detalle(6);

        assertEquals(6, respuesta.protocolo().id());
        assertTrue(respuesta.pruebas().isEmpty());
        assertTrue(respuesta.historial().isEmpty());
    }

    @Test
    void historialDevuelveLosPasosOrdenados() {
        when(protocoloRepository.findById(7)).thenReturn(Optional.of(protocolo(7, "REGISTRADO_TERRENO")));
        when(historialRepository.findByIdProtocoloOrderByIdAsc(7)).thenReturn(List.of(
                HistorialEstado.builder()
                        .id(30).idProtocolo(7).estadoAnterior("BORRADOR")
                        .estadoNuevo("REGISTRADO_TERRENO").idUsuario(3)
                        .fechaHora("2026-11-24 12:00").motivo("").build()
        ));

        assertEquals(List.of(new HistorialResponse(
                30, "BORRADOR", "REGISTRADO_TERRENO", 3, "2026-11-24 12:00", ""
        )), protocoloService.historial(7));
    }

    @Test
    void operacionesFallanCuandoElProtocoloNoExiste() {
        when(protocoloRepository.findById(99)).thenReturn(Optional.empty());

        assertNoEncontrado(() -> protocoloService.obtener(99));
        assertNoEncontrado(() -> protocoloService.detalle(99));
        assertNoEncontrado(() -> protocoloService.historial(99));
        assertNoEncontrado(() -> protocoloService.actualizarAmbientes(
                99, new AmbientesRequest(20.0, 50.0, "")));
        assertNoEncontrado(() -> protocoloService.guardarPrueba(
                99, new PruebaRequest("TTR", "", true, "", 1, "APROBADO", "", Map.of())));
        assertNoEncontrado(() -> protocoloService.cambiarEstado(
                99, new EstadoProtocoloRequest("ANULADO", 1, "Duplicado")));
    }

    @Test
    void listarPropagaLosErroresDelRepositorio() {
        IllegalStateException fallo = new IllegalStateException("Error de consulta");
        when(protocoloRepository.findAllByOrderByFechaHoraPruebaDesc()).thenThrow(fallo);

        assertSame(fallo, assertThrows(IllegalStateException.class,
                () -> protocoloService.listar(null, null)));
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

    private TipoPrueba tipo(Integer id, String codigo) {
        return TipoPrueba.builder().id(id).codigo(codigo).nombre("Prueba " + codigo).build();
    }

    private TipoEquipoPrueba par(Integer idTipoEquipo, Integer idTipoPrueba) {
        return TipoEquipoPrueba.builder()
                .id(new TipoEquipoPruebaId(idTipoEquipo, idTipoPrueba))
                .build();
    }

    private void assertNoEncontrado(Runnable accion) {
        ResponseStatusException error = assertThrows(ResponseStatusException.class, accion::run);
        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
    }
}
