package cl.induztek.protocolos_service.service;

import cl.induztek.protocolos_service.dto.PruebaRequest;
import cl.induztek.protocolos_service.dto.PruebaResponse;
import cl.induztek.protocolos_service.model.Medicion;
import cl.induztek.protocolos_service.model.Protocolo;
import cl.induztek.protocolos_service.model.Prueba;
import cl.induztek.protocolos_service.model.TipoPrueba;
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

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProtocoloServicePruebasTest {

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
    private ArgumentCaptor<Prueba> pruebaCaptor;
    @Captor
    private ArgumentCaptor<Medicion> medicionCaptor;
    @InjectMocks
    private ProtocoloService protocoloService;

    @Test
    void guardarPruebaExigeUnCodigoDeTipoNoVacio() {
        prepararProtocolo("BORRADOR");

        ResponseStatusException nulo = assertBadRequest(() -> protocoloService.guardarPrueba(
                1, new PruebaRequest(null, "", true, "", 1, "APROBADO", "", Map.of())));
        assertTrue(nulo.getReason().contains("necesita un tipo"));

        ResponseStatusException blanco = assertBadRequest(() -> protocoloService.guardarPrueba(
                1, new PruebaRequest("   ", "", true, "", 1, "APROBADO", "", Map.of())));
        assertTrue(blanco.getReason().contains("necesita un tipo"));

        verifyNoInteractions(tipoPruebaRepository, pruebaRepository, medicionRepository);
    }

    @Test
    void guardarPruebaRechazaUnTipoInexistente() {
        prepararProtocolo("BORRADOR");
        when(tipoPruebaRepository.findByCodigo("TTR")).thenReturn(Optional.empty());

        ResponseStatusException error = assertBadRequest(() -> protocoloService.guardarPrueba(
                1, new PruebaRequest("TTR", "", true, "", 1, "APROBADO", "", Map.of())));

        assertTrue(error.getReason().contains("tipo de prueba no existe"));
        verifyNoInteractions(pruebaRepository, medicionRepository);
    }

    @Test
    void guardarPruebaRealizadaExigeResultado() {
        prepararProtocolo("BORRADOR");
        prepararTipo();

        ResponseStatusException error = assertBadRequest(() -> protocoloService.guardarPrueba(
                1, new PruebaRequest("TTR", "", true, "", 1, null, "", Map.of())));

        assertTrue(error.getReason().contains("necesita un resultado"));
        verifyNoInteractions(pruebaRepository, medicionRepository);
    }

    @Test
    void guardarPruebaRechazaUnResultadoInvalido() {
        prepararProtocolo("BORRADOR");
        prepararTipo();

        ResponseStatusException error = assertBadRequest(() -> protocoloService.guardarPrueba(
                1, new PruebaRequest("TTR", "", true, "", 1, "APROBADA", "", Map.of())));

        assertTrue(error.getReason().contains("APROBADO, OBSERVADO o RECHAZADO"));
        verifyNoInteractions(pruebaRepository, medicionRepository);
    }

    @Test
    void guardarPruebaNoRealizadaExigeMotivo() {
        prepararProtocolo("BORRADOR");
        prepararTipo();

        ResponseStatusException nulo = assertBadRequest(() -> protocoloService.guardarPrueba(
                1, new PruebaRequest("TTR", "", null, null, null, null, "", null)));
        assertTrue(nulo.getReason().contains("motivo"));

        ResponseStatusException blanco = assertBadRequest(() -> protocoloService.guardarPrueba(
                1, new PruebaRequest("TTR", "", null, "   ", null, null, "", null)));
        assertTrue(blanco.getReason().contains("motivo"));

        verifyNoInteractions(pruebaRepository, medicionRepository);
    }

    @Test
    void guardarPruebaReemplazaLaAnteriorYGuardaLasMediciones() {
        prepararProtocolo("BORRADOR");
        prepararTipo();
        Prueba anterior = Prueba.builder().id(20).idProtocolo(1).codigoTipoPrueba("TTR").build();
        when(pruebaRepository.findFirstByIdProtocoloAndCodigoTipoPruebaAndElementoOrderByIdDesc(
                1, "TTR", "")).thenReturn(Optional.of(anterior));
        asignarIdAlGuardarPrueba(30);
        when(medicionRepository.findByIdPruebaOrderByIdAsc(30)).thenReturn(List.of(
                Medicion.builder().idPrueba(30).codigoParametro("tension").valor("12.5").build(),
                Medicion.builder().idPrueba(30).codigoParametro("corriente").valor("error").build()
        ));
        Map<String, Double> mediciones = new LinkedHashMap<>();
        mediciones.put("tension", 12.5);
        mediciones.put("corriente", 0.8);

        PruebaResponse respuesta = protocoloService.guardarPrueba(1, new PruebaRequest(
                "TTR", null, true, null, 7, "APROBADO", null, mediciones));

        assertEquals(30, respuesta.id());
        assertEquals("TTR", respuesta.codigoTipoPrueba());
        assertEquals("", respuesta.elemento());
        assertEquals("UNICA", respuesta.momento());
        assertEquals(Boolean.TRUE, respuesta.realizada());
        assertEquals("", respuesta.motivoNoRealizada());
        assertEquals(7, respuesta.idInstrumento());
        assertEquals("APROBADO", respuesta.resultado());
        assertEquals("", respuesta.comentario());
        assertEquals(Double.valueOf(12.5), respuesta.mediciones().get("tension"));
        assertEquals(Double.valueOf(0.0), respuesta.mediciones().get("corriente"));

        verify(medicionRepository).deleteByIdPrueba(20);
        verify(pruebaRepository).delete(anterior);
        verify(pruebaRepository).save(pruebaCaptor.capture());
        Prueba guardada = pruebaCaptor.getValue();
        assertEquals(1, guardada.getIdProtocolo());
        assertEquals("TTR", guardada.getCodigoTipoPrueba());
        assertEquals("", guardada.getElemento());
        assertEquals("UNICA", guardada.getMomento());
        assertEquals(Boolean.TRUE, guardada.getRealizada());
        assertEquals("", guardada.getMotivoNoRealizada());
        assertEquals(7, guardada.getIdInstrumento());
        assertEquals("APROBADO", guardada.getResultado());
        assertEquals("", guardada.getComentario());

        verify(medicionRepository, times(2)).save(medicionCaptor.capture());
        List<Medicion> guardadas = medicionCaptor.getAllValues();
        assertEquals(30, guardadas.get(0).getIdPrueba());
        assertEquals("tension", guardadas.get(0).getCodigoParametro());
        assertEquals("12.5", guardadas.get(0).getValor());
        assertEquals("corriente", guardadas.get(1).getCodigoParametro());
        assertEquals("0.8", guardadas.get(1).getValor());
    }

    @Test
    void guardarPruebaNoRealizadaConservaElMotivoYOmiteMediciones() {
        prepararProtocolo("BORRADOR");
        prepararTipo();
        when(pruebaRepository.findFirstByIdProtocoloAndCodigoTipoPruebaAndElementoOrderByIdDesc(
                1, "TTR", "Unidad 1")).thenReturn(Optional.empty());
        asignarIdAlGuardarPrueba(31);
        sinMediciones(31);

        PruebaResponse respuesta = protocoloService.guardarPrueba(1, new PruebaRequest(
                "TTR", "Unidad 1", false, "Sin acceso", null, null, "Pendiente",
                Map.of("tension", 1.0)));

        assertEquals(31, respuesta.id());
        assertEquals("Unidad 1", respuesta.elemento());
        assertEquals(Boolean.FALSE, respuesta.realizada());
        assertEquals("Sin acceso", respuesta.motivoNoRealizada());
        assertNull(respuesta.idInstrumento());
        assertNull(respuesta.resultado());
        assertEquals("Pendiente", respuesta.comentario());
        assertTrue(respuesta.mediciones().isEmpty());

        verify(pruebaRepository).save(pruebaCaptor.capture());
        assertEquals(Boolean.FALSE, pruebaCaptor.getValue().getRealizada());
        assertEquals("Sin acceso", pruebaCaptor.getValue().getMotivoNoRealizada());
        verify(medicionRepository, never()).save(any());
        verify(medicionRepository, never()).deleteByIdPrueba(any());
        verify(pruebaRepository, never()).delete(any());
    }

    @Test
    void guardarPruebaRealizadaAceptaUnMapaDeMedicionesNulo() {
        prepararProtocolo("BORRADOR");
        prepararTipo();
        when(pruebaRepository.findFirstByIdProtocoloAndCodigoTipoPruebaAndElementoOrderByIdDesc(
                1, "TTR", "")).thenReturn(Optional.empty());
        asignarIdAlGuardarPrueba(32);
        sinMediciones(32);

        PruebaResponse respuesta = protocoloService.guardarPrueba(1, new PruebaRequest(
                "TTR", "", true, "", null, "OBSERVADO", "", null));

        assertEquals(32, respuesta.id());
        assertEquals("OBSERVADO", respuesta.resultado());
        assertTrue(respuesta.mediciones().isEmpty());
        verify(medicionRepository, never()).save(any());
    }

    @Test
    void guardarPruebaEnObservadoAceptaMedicionesVacias() {
        prepararProtocolo("OBSERVADO");
        prepararTipo();
        when(pruebaRepository.findFirstByIdProtocoloAndCodigoTipoPruebaAndElementoOrderByIdDesc(
                1, "TTR", "")).thenReturn(Optional.empty());
        asignarIdAlGuardarPrueba(33);
        sinMediciones(33);

        PruebaResponse respuesta = protocoloService.guardarPrueba(1, new PruebaRequest(
                "TTR", "", true, "", 2, "RECHAZADO", "Sin observaciones", Map.of()));

        assertEquals(33, respuesta.id());
        assertEquals(Boolean.TRUE, respuesta.realizada());
        assertEquals("RECHAZADO", respuesta.resultado());
        assertTrue(respuesta.mediciones().isEmpty());
        verify(pruebaRepository).save(any(Prueba.class));
        verify(medicionRepository, never()).save(any());
    }

    private Protocolo prepararProtocolo(String estado) {
        Protocolo protocolo = Protocolo.builder()
                .id(1)
                .numero("PT-2026-1")
                .idVisita(4)
                .idEquipo(2)
                .idUsuarioRegistra(3)
                .fechaHoraPrueba("2026-11-24 10:00")
                .estado(estado)
                .observaciones("Observaciones")
                .build();
        when(protocoloRepository.findById(1)).thenReturn(Optional.of(protocolo));
        return protocolo;
    }

    private void prepararTipo() {
        when(tipoPruebaRepository.findByCodigo("TTR")).thenReturn(Optional.of(
                TipoPrueba.builder().id(1).codigo("TTR").nombre("Transformación").build()));
    }

    private void asignarIdAlGuardarPrueba(Integer id) {
        when(pruebaRepository.save(any(Prueba.class))).thenAnswer(invocacion -> {
            Prueba prueba = invocacion.getArgument(0);
            prueba.setId(id);
            return prueba;
        });
    }

    private void sinMediciones(Integer idPrueba) {
        when(medicionRepository.findByIdPruebaOrderByIdAsc(idPrueba)).thenReturn(List.of());
    }

    private ResponseStatusException assertBadRequest(Runnable accion) {
        ResponseStatusException error = assertThrows(ResponseStatusException.class, accion::run);
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        return error;
    }
}
