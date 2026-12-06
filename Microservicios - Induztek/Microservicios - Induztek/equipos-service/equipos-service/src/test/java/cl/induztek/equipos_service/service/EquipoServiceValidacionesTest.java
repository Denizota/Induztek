package cl.induztek.equipos_service.service;

import cl.induztek.equipos_service.dto.EquipoRequest;
import cl.induztek.equipos_service.model.Equipo;
import cl.induztek.equipos_service.model.Instalacion;
import cl.induztek.equipos_service.model.TipoEquipo;
import cl.induztek.equipos_service.repository.EquipoRepository;
import cl.induztek.equipos_service.repository.InstalacionRepository;
import cl.induztek.equipos_service.repository.InstrumentoRepository;
import cl.induztek.equipos_service.repository.TipoEquipoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EquipoServiceValidacionesTest {

    @Mock
    private EquipoRepository equipoRepository;

    @Mock
    private InstalacionRepository instalacionRepository;

    @Mock
    private TipoEquipoRepository tipoEquipoRepository;

    @Mock
    private InstrumentoRepository instrumentoRepository;

    @InjectMocks
    private EquipoService equipoService;

    @Test
    void instrumentosVencidosRechazaFechaNulaOBlanca() {
        ResponseStatusException nula = assertThrows(ResponseStatusException.class,
                () -> equipoService.instrumentosVencidos(null));
        ResponseStatusException blanca = assertThrows(ResponseStatusException.class,
                () -> equipoService.instrumentosVencidos("   "));

        assertEquals(HttpStatus.BAD_REQUEST, nula.getStatusCode());
        assertEquals("Falta la fecha de hoy (aaaa-mm-dd)", nula.getReason());
        assertEquals(HttpStatus.BAD_REQUEST, blanca.getStatusCode());
        assertEquals("Falta la fecha de hoy (aaaa-mm-dd)", blanca.getReason());
        verifyNoInteractions(instrumentoRepository);
    }

    @Test
    void crearRechazaUnEquipoSinInstalacion() {
        EquipoRequest datos = new EquipoRequest(
                null, "TR-01", 1, null, null, null, null, null, null, null, null, null, null
        );

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> equipoService.crear(datos));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        assertEquals("El equipo necesita una instalación", error.getReason());
        verifyNoInteractions(equipoRepository, instalacionRepository, tipoEquipoRepository);
    }

    @Test
    void crearRechazaTipoNuloOInexistente() {
        ResponseStatusException nulo = assertThrows(ResponseStatusException.class,
                () -> equipoService.crear(datos(null, "TR-01")));
        when(tipoEquipoRepository.findById(1)).thenReturn(Optional.empty());
        ResponseStatusException inexistente = assertThrows(ResponseStatusException.class,
                () -> equipoService.crear(datos(1, "TR-01")));

        assertEquals(HttpStatus.BAD_REQUEST, nulo.getStatusCode());
        assertEquals("El tipo de equipo no existe", nulo.getReason());
        assertEquals(HttpStatus.BAD_REQUEST, inexistente.getStatusCode());
        assertEquals("El tipo de equipo no existe", inexistente.getReason());
        verifyNoInteractions(equipoRepository, instalacionRepository);
    }

    @Test
    void crearRechazaTagNuloOBlanco() {
        when(tipoEquipoRepository.findById(1)).thenReturn(Optional.of(tipo()));

        ResponseStatusException nulo = assertThrows(ResponseStatusException.class,
                () -> equipoService.crear(datos(1, null)));
        ResponseStatusException blanco = assertThrows(ResponseStatusException.class,
                () -> equipoService.crear(datos(1, "\t")));

        assertEquals(HttpStatus.BAD_REQUEST, nulo.getStatusCode());
        assertEquals("El equipo necesita un tag", nulo.getReason());
        assertEquals(HttpStatus.BAD_REQUEST, blanco.getStatusCode());
        assertEquals("El equipo necesita un tag", blanco.getReason());
        verifyNoInteractions(equipoRepository, instalacionRepository);
    }

    @Test
    void crearRechazaUnaInstalacionInexistente() {
        when(tipoEquipoRepository.findById(1)).thenReturn(Optional.of(tipo()));
        when(instalacionRepository.findById(2)).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> equipoService.crear(datos(1, "TR-01")));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        assertEquals("La instalación indicada no existe", error.getReason());
        verifyNoInteractions(equipoRepository);
    }

    @Test
    void crearRechazaUnTagDuplicado() {
        prepararExistencias();
        when(equipoRepository.findByIdInstalacionAndTag(2, "TR-01"))
                .thenReturn(Optional.of(Equipo.builder().id(11).idInstalacion(2).tag("TR-01").build()));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> equipoService.crear(datos(1, "TR-01")));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        assertEquals("Ese tag ya existe en la instalación", error.getReason());
        verify(equipoRepository, never()).save(any(Equipo.class));
    }

    @Test
    void actualizarFallaSiElEquipoNoExisteAntesDeValidar() {
        when(equipoRepository.findById(99)).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> equipoService.actualizar(99, new EquipoRequest(
                        null, null, null, null, null, null, null, null, null, null, null, null, null
                )));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        assertEquals("Equipo no encontrado", error.getReason());
        verifyNoInteractions(instalacionRepository, tipoEquipoRepository);
    }

    @Test
    void actualizarTambienValidaLaInstalacion() {
        when(equipoRepository.findById(10)).thenReturn(Optional.of(equipo()));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> equipoService.actualizar(10, new EquipoRequest(
                        null, "TR-01", 1, null, null, null, null, null, null, null, null, null, null
                )));

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        assertEquals("El equipo necesita una instalación", error.getReason());
        verify(equipoRepository, never()).save(any(Equipo.class));
    }

    @Test
    void actualizarRechazaUnTagQuePerteneceAOtroEquipo() {
        when(equipoRepository.findById(10)).thenReturn(Optional.of(equipo()));
        prepararExistencias();
        when(equipoRepository.findByIdInstalacionAndTag(2, "TR-01"))
                .thenReturn(Optional.of(Equipo.builder().id(11).idInstalacion(2).tag("TR-01").build()));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> equipoService.actualizar(10, datos(1, "TR-01")));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        assertEquals("Ese tag ya existe en la instalación", error.getReason());
        verify(equipoRepository, never()).save(any(Equipo.class));
    }

    @Test
    void obtenerFallaSiElEquipoNoExiste() {
        when(equipoRepository.findById(99)).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> equipoService.obtener(99));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        assertEquals("Equipo no encontrado", error.getReason());
        verifyNoInteractions(instalacionRepository, tipoEquipoRepository);
    }

    @Test
    void eliminarFallaSiElEquipoNoExiste() {
        when(equipoRepository.findById(99)).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> equipoService.eliminar(99));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        assertEquals("Equipo no encontrado", error.getReason());
        verify(equipoRepository, never()).delete(any(Equipo.class));
    }

    @Test
    void listarPropagaLosErroresDelRepositorio() {
        IllegalStateException fallo = new IllegalStateException("fallo al listar");
        when(equipoRepository.findAll()).thenThrow(fallo);

        assertSame(fallo, assertThrows(IllegalStateException.class,
                () -> equipoService.listar(null, null)));
    }

    @Test
    void instrumentosVencidosPropagaLosErroresDelRepositorio() {
        IllegalStateException fallo = new IllegalStateException("fallo al consultar vencidos");
        when(instrumentoRepository.findByFechaVenceLessThanOrderByFechaVenceAsc("2026-11-24"))
                .thenThrow(fallo);

        assertSame(fallo, assertThrows(IllegalStateException.class,
                () -> equipoService.instrumentosVencidos("2026-11-24")));
    }

    @Test
    void crearPropagaLosErroresAlGuardar() {
        IllegalStateException fallo = new IllegalStateException("fallo al guardar");
        prepararExistencias();
        when(equipoRepository.findByIdInstalacionAndTag(2, "TR-01")).thenReturn(Optional.empty());
        when(equipoRepository.save(any(Equipo.class))).thenThrow(fallo);

        assertSame(fallo, assertThrows(IllegalStateException.class,
                () -> equipoService.crear(datos(1, "TR-01"))));
    }

    @Test
    void actualizarPropagaLosErroresAlGuardar() {
        IllegalStateException fallo = new IllegalStateException("fallo al actualizar");
        when(equipoRepository.findById(10)).thenReturn(Optional.of(equipo()));
        prepararExistencias();
        when(equipoRepository.findByIdInstalacionAndTag(2, "TR-01")).thenReturn(Optional.empty());
        when(equipoRepository.save(any(Equipo.class))).thenThrow(fallo);

        assertSame(fallo, assertThrows(IllegalStateException.class,
                () -> equipoService.actualizar(10, datos(1, "TR-01"))));
    }

    @Test
    void eliminarPropagaLosErroresDelRepositorio() {
        IllegalStateException fallo = new IllegalStateException("fallo al eliminar");
        Equipo equipo = equipo();
        when(equipoRepository.findById(10)).thenReturn(Optional.of(equipo));
        doThrow(fallo).when(equipoRepository).delete(equipo);

        assertSame(fallo, assertThrows(IllegalStateException.class,
                () -> equipoService.eliminar(10)));
    }

    private void prepararExistencias() {
        when(tipoEquipoRepository.findById(1)).thenReturn(Optional.of(tipo()));
        when(instalacionRepository.findById(2)).thenReturn(Optional.of(instalacion()));
    }

    private EquipoRequest datos(Integer idTipoEquipo, String tag) {
        return new EquipoRequest(
                2, tag, idTipoEquipo, null, null, null, null, null, null, null, null, null, null
        );
    }

    private Equipo equipo() {
        return Equipo.builder()
                .id(10)
                .idInstalacion(2)
                .tag("TR-01")
                .idTipoEquipo(1)
                .build();
    }

    private TipoEquipo tipo() {
        return TipoEquipo.builder()
                .id(1)
                .nombre("Transformador")
                .clasificacion("PRIMARIO")
                .build();
    }

    private Instalacion instalacion() {
        return Instalacion.builder()
                .id(2)
                .idUsuarioCliente(7)
                .nombre("Planta Lampa")
                .build();
    }
}
