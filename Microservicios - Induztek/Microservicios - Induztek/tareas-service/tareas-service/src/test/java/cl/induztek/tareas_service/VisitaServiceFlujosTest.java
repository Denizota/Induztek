package cl.induztek.tareas_service;

import cl.induztek.tareas_service.client.ProtocoloClient;
import cl.induztek.tareas_service.dto.CierreRequest;
import cl.induztek.tareas_service.dto.ProtocoloDto;
import cl.induztek.tareas_service.dto.VisitaRequest;
import cl.induztek.tareas_service.model.RecepcionActa;
import cl.induztek.tareas_service.model.Visita;
import cl.induztek.tareas_service.model.VisitaParticipante;
import cl.induztek.tareas_service.model.VisitaParticipanteId;
import cl.induztek.tareas_service.repository.RecepcionActaRepository;
import cl.induztek.tareas_service.repository.VisitaParticipanteRepository;
import cl.induztek.tareas_service.repository.VisitaRepository;
import cl.induztek.tareas_service.service.VisitaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VisitaServiceFlujosTest {

    @Mock
    private VisitaRepository visitaRepository;

    @Mock
    private VisitaParticipanteRepository participanteRepository;

    @Mock
    private RecepcionActaRepository actaRepository;

    @Mock
    private ProtocoloClient protocoloClient;

    @InjectMocks
    private VisitaService visitaService;

    private Visita visita;

    @BeforeEach
    void prepararVisita() {
        visita = Visita.builder()
                .id(1)
                .numeroOt("OT-2026-1301")
                .idInstalacion(3)
                .fecha("2026-11-24")
                .tipoVisita("SOLO_PRUEBAS")
                .idIngenieroCargo(2)
                .descripcionMantenimiento("Revisión eléctrica")
                .build();
    }

    @Test
    void listarPorIngenieroFiltraLaInstalacion() {
        Visita otraInstalacion = Visita.builder().id(2).idInstalacion(9).build();
        when(visitaRepository.buscarPorIngeniero(2)).thenReturn(List.of(visita, otraInstalacion));

        var respuesta = visitaService.listar(3, 2);

        assertEquals(1, respuesta.size());
        assertEquals(1, respuesta.get(0).id());
    }

    @Test
    void listarPorInstalacionDevuelveLasVisitas() {
        when(visitaRepository.findByIdInstalacionOrderByFechaDesc(3)).thenReturn(List.of(visita));

        var respuesta = visitaService.listar(3, null);

        assertEquals("OT-2026-1301", respuesta.get(0).numeroOt());
    }

    @Test
    void listarSinFiltrosDevuelveTodasLasVisitas() {
        when(visitaRepository.findAllByOrderByFechaDesc()).thenReturn(List.of(visita));

        var respuesta = visitaService.listar(null, null);

        assertEquals(1, respuesta.size());
    }

    @Test
    void listarAbiertasPorInstalacion() {
        when(visitaRepository.findByIdInstalacionAndFechaHoraCierreIsNullOrderByIdAsc(3))
                .thenReturn(List.of(visita));

        var respuesta = visitaService.listarAbiertas(3);

        assertEquals(1, respuesta.size());
    }

    @Test
    void listarAbiertasSinInstalacion() {
        when(visitaRepository.findByFechaHoraCierreIsNullOrderByIdAsc()).thenReturn(List.of(visita));

        var respuesta = visitaService.listarAbiertas(null);

        assertEquals("SOLO_PRUEBAS", respuesta.get(0).tipoVisita());
    }

    @Test
    void detalleIncluyeParticipantesYActa() {
        RecepcionActa acta = RecepcionActa.builder()
                .idVisita(1)
                .receptorNombre("Ana Pérez")
                .receptorRut("17.284.519-3")
                .receptorCargo("Administradora")
                .fechaHoraRecepcion("2026-11-24 18:30")
                .build();
        when(visitaRepository.findById(1)).thenReturn(Optional.of(visita));
        when(participanteRepository.findByIdIdVisitaOrderByIdIdUsuarioAsc(1))
                .thenReturn(List.of(participante(5), participante(7)));
        when(actaRepository.findById(1)).thenReturn(Optional.of(acta));

        var respuesta = visitaService.detalle(1);

        assertEquals(List.of(5, 7), respuesta.participantes());
        assertEquals("Ana Pérez", respuesta.acta().receptorNombre());
        assertEquals("2026-11-24 18:30", respuesta.acta().fechaHoraRecepcion());
    }

    @Test
    void detalleSinActaDevuelveNull() {
        when(visitaRepository.findById(1)).thenReturn(Optional.of(visita));
        when(participanteRepository.findByIdIdVisitaOrderByIdIdUsuarioAsc(1)).thenReturn(List.of());
        when(actaRepository.findById(1)).thenReturn(Optional.empty());

        var respuesta = visitaService.detalle(1);

        assertTrue(respuesta.participantes().isEmpty());
        assertNull(respuesta.acta());
    }

    @Test
    void crearRespetaLosDatosEnviados() {
        when(visitaRepository.count()).thenReturn(4L);
        when(visitaRepository.save(any(Visita.class)))
                .thenAnswer(invocacion -> invocacion.getArgument(0));

        var respuesta = visitaService.crear(new VisitaRequest(
                3, "2026-11-20", "MANTENIMIENTO", 8, "Cambio de fusibles"
        ));

        assertEquals("OT-2026-1305", respuesta.numeroOt());
        assertEquals("2026-11-20", respuesta.fecha());
        assertEquals("MANTENIMIENTO", respuesta.tipoVisita());
        assertEquals(8, respuesta.idIngenieroCargo());
        assertEquals("Cambio de fusibles", respuesta.descripcionMantenimiento());
    }

    @Test
    void agregarParticipanteNuevoLoGuarda() {
        when(visitaRepository.findById(1)).thenReturn(Optional.of(visita));
        when(participanteRepository.existsByIdIdVisitaAndIdIdUsuario(1, 5)).thenReturn(false);
        when(participanteRepository.findByIdIdVisitaOrderByIdIdUsuarioAsc(1))
                .thenReturn(List.of(participante(5)));

        var respuesta = visitaService.agregarParticipante(1, 5);

        assertEquals(List.of(5), respuesta);
        verify(participanteRepository).save(any(VisitaParticipante.class));
    }

    @Test
    void agregarParticipanteRepetidoNoLoVuelveAGuardar() {
        when(visitaRepository.findById(1)).thenReturn(Optional.of(visita));
        when(participanteRepository.existsByIdIdVisitaAndIdIdUsuario(1, 5)).thenReturn(true);
        when(participanteRepository.findByIdIdVisitaOrderByIdIdUsuarioAsc(1))
                .thenReturn(List.of(participante(5)));

        var respuesta = visitaService.agregarParticipante(1, 5);

        assertEquals(List.of(5), respuesta);
        verify(participanteRepository, never()).save(any(VisitaParticipante.class));
    }

    @Test
    void agregarParticipanteSinUsuarioFalla() {
        when(visitaRepository.findById(1)).thenReturn(Optional.of(visita));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> visitaService.agregarParticipante(1, null));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
    }

    @Test
    void quitarParticipanteEliminaElRegistro() {
        when(visitaRepository.findById(1)).thenReturn(Optional.of(visita));
        when(participanteRepository.findByIdIdVisitaOrderByIdIdUsuarioAsc(1)).thenReturn(List.of());

        var respuesta = visitaService.quitarParticipante(1, 5);

        assertTrue(respuesta.isEmpty());
        verify(participanteRepository).deleteByIdIdVisitaAndIdIdUsuario(1, 5);
    }

    @Test
    void cerrarGuardaElActaYCierraLaVisita() {
        when(visitaRepository.findById(1)).thenReturn(Optional.of(visita));
        when(protocoloClient.listarPorVisita(1)).thenReturn(List.of(
                new ProtocoloDto(1, "PT-1", 10, "REGISTRADO_TERRENO"),
                new ProtocoloDto(2, "PT-2", 11, "ANULADO")
        ));
        when(actaRepository.findById(1)).thenReturn(Optional.empty());
        when(actaRepository.save(any(RecepcionActa.class)))
                .thenAnswer(invocacion -> invocacion.getArgument(0));
        when(visitaRepository.save(any(Visita.class)))
                .thenAnswer(invocacion -> invocacion.getArgument(0));

        var respuesta = visitaService.cerrar(1, new CierreRequest(
                "Ana Pérez", "17.284.519-3", "Administradora"
        ));

        assertEquals(1, respuesta.idVisita());
        assertEquals("Ana Pérez", respuesta.receptorNombre());
        assertEquals("17.284.519-3", respuesta.receptorRut());
        assertEquals("Administradora", respuesta.receptorCargo());
        assertFalse(respuesta.fechaHoraRecepcion().isBlank());
        assertFalse(visita.getFechaHoraCierre().isBlank());
        verify(actaRepository).save(any(RecepcionActa.class));
        verify(visitaRepository).save(visita);
    }

    @Test
    void cerrarExigeNombreDelReceptor() {
        when(visitaRepository.findById(1)).thenReturn(Optional.of(visita));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> visitaService.cerrar(1, new CierreRequest(" ", "17.284.519-3", "Administradora")));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
    }

    @Test
    void cerrarExigeRutDelReceptor() {
        when(visitaRepository.findById(1)).thenReturn(Optional.of(visita));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> visitaService.cerrar(1, new CierreRequest("Ana Pérez", null, "Administradora")));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
    }

    @Test
    void cerrarExigeCargoDelReceptor() {
        when(visitaRepository.findById(1)).thenReturn(Optional.of(visita));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> visitaService.cerrar(1, new CierreRequest("Ana Pérez", "17.284.519-3", "")));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
    }

    @Test
    void actaExistenteDevuelveLaRecepcion() {
        RecepcionActa acta = RecepcionActa.builder()
                .idVisita(1)
                .receptorNombre("Ana Pérez")
                .receptorRut("17.284.519-3")
                .receptorCargo("Administradora")
                .fechaHoraRecepcion("2026-11-24 18:30")
                .build();
        when(visitaRepository.findById(1)).thenReturn(Optional.of(visita));
        when(actaRepository.findById(1)).thenReturn(Optional.of(acta));

        var respuesta = visitaService.acta(1);

        assertEquals("Ana Pérez", respuesta.receptorNombre());
    }

    @Test
    void actaInexistenteFalla() {
        when(visitaRepository.findById(1)).thenReturn(Optional.of(visita));
        when(actaRepository.findById(1)).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> visitaService.acta(1));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
    }

    private VisitaParticipante participante(int idUsuario) {
        return VisitaParticipante.builder()
                .id(new VisitaParticipanteId(1, idUsuario))
                .build();
    }
}
