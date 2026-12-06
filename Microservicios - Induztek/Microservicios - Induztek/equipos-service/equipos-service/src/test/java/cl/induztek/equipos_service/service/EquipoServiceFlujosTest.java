package cl.induztek.equipos_service.service;

import cl.induztek.equipos_service.dto.EquipoRequest;
import cl.induztek.equipos_service.dto.EquipoResponse;
import cl.induztek.equipos_service.model.Equipo;
import cl.induztek.equipos_service.model.Instalacion;
import cl.induztek.equipos_service.model.Instrumento;
import cl.induztek.equipos_service.model.TipoEquipo;
import cl.induztek.equipos_service.repository.EquipoRepository;
import cl.induztek.equipos_service.repository.InstalacionRepository;
import cl.induztek.equipos_service.repository.InstrumentoRepository;
import cl.induztek.equipos_service.repository.TipoEquipoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EquipoServiceFlujosTest {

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
    void listarInstalacionesSinClienteDevuelveTodas() {
        List<Instalacion> instalaciones = List.of(instalacion());
        when(instalacionRepository.findAll()).thenReturn(instalaciones);

        assertSame(instalaciones, equipoService.listarInstalaciones(null));
        verify(instalacionRepository).findAll();
    }

    @Test
    void listarInstalacionesConClienteUsaLaConsultaOrdenada() {
        List<Instalacion> instalaciones = List.of(instalacion());
        when(instalacionRepository.findByIdUsuarioClienteOrderByNombreAsc(7))
                .thenReturn(instalaciones);

        assertSame(instalaciones, equipoService.listarInstalaciones(7));
        verify(instalacionRepository).findByIdUsuarioClienteOrderByNombreAsc(7);
    }

    @Test
    void listarTiposDevuelveLosTiposDelRepositorio() {
        List<TipoEquipo> tipos = List.of(tipo());
        when(tipoEquipoRepository.findAll()).thenReturn(tipos);

        assertSame(tipos, equipoService.listarTipos());
        verify(tipoEquipoRepository).findAll();
    }

    @Test
    void listarInstrumentosUsaLaConsultaOrdenadaPorVencimiento() {
        List<Instrumento> instrumentos = List.of(instrumento());
        when(instrumentoRepository.findAllByOrderByFechaVenceAsc()).thenReturn(instrumentos);

        assertSame(instrumentos, equipoService.listarInstrumentos());
        verify(instrumentoRepository).findAllByOrderByFechaVenceAsc();
    }

    @Test
    void instrumentosVencidosConFechaDelegaLaConsulta() {
        List<Instrumento> instrumentos = List.of(instrumento());
        when(instrumentoRepository.findByFechaVenceLessThanOrderByFechaVenceAsc("2026-11-24"))
                .thenReturn(instrumentos);

        assertSame(instrumentos, equipoService.instrumentosVencidos("2026-11-24"));
        verify(instrumentoRepository).findByFechaVenceLessThanOrderByFechaVenceAsc("2026-11-24");
    }

    @Test
    void listarPorInstalacionPriorizaEseFiltroYCompletaLosNombres() {
        when(equipoRepository.findByIdInstalacionOrderByTagAsc(2)).thenReturn(List.of(equipo()));
        when(tipoEquipoRepository.findAll()).thenReturn(List.of(tipo()));
        when(instalacionRepository.findAll()).thenReturn(List.of(instalacion()));

        List<EquipoResponse> respuesta = equipoService.listar(99, 2);

        assertEquals(List.of(respuestaCompleta(10)), respuesta);
        verify(equipoRepository, never()).findAll();
        verify(instalacionRepository, never()).findByIdUsuarioClienteOrderByNombreAsc(99);
    }

    @Test
    void listarPorClienteAcumulaLosEquiposDeTodasSusInstalaciones() {
        Instalacion segunda = Instalacion.builder()
                .id(3)
                .idUsuarioCliente(7)
                .nombre("Planta Elevadora Sur")
                .build();
        TipoEquipo segundoTipo = TipoEquipo.builder()
                .id(2)
                .nombre("Interruptor")
                .clasificacion("PRIMARIO")
                .build();
        Equipo segundoEquipo = Equipo.builder()
                .id(11)
                .idInstalacion(3)
                .tag("INT-01")
                .idTipoEquipo(2)
                .build();
        when(instalacionRepository.findByIdUsuarioClienteOrderByNombreAsc(7))
                .thenReturn(List.of(instalacion(), segunda));
        when(equipoRepository.findByIdInstalacionOrderByTagAsc(2)).thenReturn(List.of(equipo()));
        when(equipoRepository.findByIdInstalacionOrderByTagAsc(3)).thenReturn(List.of(segundoEquipo));
        when(tipoEquipoRepository.findAll()).thenReturn(List.of(tipo(), segundoTipo));
        when(instalacionRepository.findAll()).thenReturn(List.of(instalacion(), segunda));

        List<EquipoResponse> respuesta = equipoService.listar(7, null);

        assertEquals(List.of("TR-01", "INT-01"), respuesta.stream().map(EquipoResponse::tag).toList());
        assertEquals(List.of("Planta Lampa", "Planta Elevadora Sur"),
                respuesta.stream().map(EquipoResponse::instalacionNombre).toList());
        assertEquals(List.of("Transformador", "Interruptor"),
                respuesta.stream().map(EquipoResponse::tipoEquipo).toList());
        verify(equipoRepository).findByIdInstalacionOrderByTagAsc(2);
        verify(equipoRepository).findByIdInstalacionOrderByTagAsc(3);
    }

    @Test
    void listarSinFiltrosUsaNombresVaciosCuandoFaltanLasRelaciones() {
        Equipo huerfano = Equipo.builder()
                .id(12)
                .idInstalacion(99)
                .tag("HUERFANO")
                .idTipoEquipo(99)
                .build();
        when(equipoRepository.findAll()).thenReturn(List.of(huerfano));
        when(tipoEquipoRepository.findAll()).thenReturn(List.of());
        when(instalacionRepository.findAll()).thenReturn(List.of());

        EquipoResponse respuesta = equipoService.listar(null, null).get(0);

        assertEquals(12, respuesta.id());
        assertEquals(99, respuesta.idInstalacion());
        assertEquals(99, respuesta.idTipoEquipo());
        assertEquals("", respuesta.instalacionNombre());
        assertEquals("", respuesta.tipoEquipo());
        assertEquals("", respuesta.clasificacion());
        verify(equipoRepository).findAll();
    }

    @Test
    void listarPorClienteSinInstalacionesDevuelveUnaListaVacia() {
        when(instalacionRepository.findByIdUsuarioClienteOrderByNombreAsc(7)).thenReturn(List.of());
        when(tipoEquipoRepository.findAll()).thenReturn(List.of());
        when(instalacionRepository.findAll()).thenReturn(List.of());

        assertEquals(List.of(), equipoService.listar(7, null));
        verify(equipoRepository, never()).findByIdInstalacionOrderByTagAsc(any(Integer.class));
    }

    @Test
    void obtenerEncontradoCompletaLaRespuesta() {
        when(equipoRepository.findById(10)).thenReturn(Optional.of(equipo()));
        prepararExistencias();

        assertEquals(respuestaCompleta(10), equipoService.obtener(10));
    }

    @Test
    void obtenerUsaNombresVaciosCuandoLasRelacionesNoExisten() {
        when(equipoRepository.findById(10)).thenReturn(Optional.of(equipo()));
        when(tipoEquipoRepository.findById(1)).thenReturn(Optional.empty());
        when(instalacionRepository.findById(2)).thenReturn(Optional.empty());

        EquipoResponse respuesta = equipoService.obtener(10);

        assertEquals("", respuesta.instalacionNombre());
        assertEquals("", respuesta.tipoEquipo());
        assertEquals("", respuesta.clasificacion());
    }

    @Test
    void crearGuardaTodosLosDatosYDevuelveLaRespuesta() {
        prepararExistencias();
        when(equipoRepository.findByIdInstalacionAndTag(2, "TR-01")).thenReturn(Optional.empty());
        when(equipoRepository.save(any(Equipo.class))).thenAnswer(invocacion -> {
            Equipo guardado = invocacion.getArgument(0);
            guardado.setId(50);
            return guardado;
        });

        EquipoResponse respuesta = equipoService.crear(datosCompletos());

        assertEquals(respuestaCompleta(50), respuesta);
        ArgumentCaptor<Equipo> captor = ArgumentCaptor.forClass(Equipo.class);
        verify(equipoRepository).save(captor.capture());
        Equipo guardado = captor.getValue();
        assertEquals(2, guardado.getIdInstalacion());
        assertEquals("TR-01", guardado.getTag());
        assertEquals(1, guardado.getIdTipoEquipo());
        assertEquals("Rhona", guardado.getMarca());
        assertEquals("RH-18733", guardado.getModelo());
        assertEquals("RH-18733", guardado.getNumeroSerie());
        assertEquals(2012, guardado.getAnioFabricacion());
        assertEquals(1500.0, guardado.getPotenciaKva());
        assertEquals(12.0, guardado.getTensionPrimariaKv());
        assertEquals(0.4, guardado.getTensionSecundariaKv());
        assertEquals(5.0, guardado.getCorrienteNominalA());
        assertEquals(100.0, guardado.getMaxContactosUohm());
        assertEquals("Observaciones", guardado.getObservaciones());
    }

    @Test
    void crearNormalizaLosCamposOpcionalesNulos() {
        prepararExistencias();
        when(equipoRepository.findByIdInstalacionAndTag(2, "TR-01")).thenReturn(Optional.empty());
        when(equipoRepository.save(any(Equipo.class))).thenAnswer(invocacion -> {
            Equipo guardado = invocacion.getArgument(0);
            guardado.setId(51);
            return guardado;
        });

        EquipoResponse respuesta = equipoService.crear(datosSinOpcionales());

        assertEquals(51, respuesta.id());
        assertEquals("", respuesta.marca());
        assertEquals("", respuesta.modelo());
        assertEquals("", respuesta.numeroSerie());
        assertEquals("", respuesta.observaciones());
        assertNull(respuesta.anioFabricacion());
        assertNull(respuesta.potenciaKva());
        assertNull(respuesta.tensionPrimariaKv());
        assertNull(respuesta.tensionSecundariaKv());
        assertNull(respuesta.corrienteNominalA());
        assertNull(respuesta.maxContactosUohm());
        ArgumentCaptor<Equipo> captor = ArgumentCaptor.forClass(Equipo.class);
        verify(equipoRepository).save(captor.capture());
        assertEquals("", captor.getValue().getMarca());
        assertEquals("", captor.getValue().getModelo());
        assertEquals("", captor.getValue().getNumeroSerie());
        assertEquals("", captor.getValue().getObservaciones());
    }

    @Test
    void actualizarModificaElEquipoYPermiteConservarSuTag() {
        Equipo equipo = equipo();
        equipo.setMarca("Anterior");
        when(equipoRepository.findById(10)).thenReturn(Optional.of(equipo));
        prepararExistencias();
        when(equipoRepository.findByIdInstalacionAndTag(2, "TR-01")).thenReturn(Optional.of(equipo));
        when(equipoRepository.save(any(Equipo.class))).thenAnswer(invocacion -> invocacion.getArgument(0));

        EquipoResponse respuesta = equipoService.actualizar(10, datosCompletos());

        assertEquals(respuestaCompleta(10), respuesta);
        ArgumentCaptor<Equipo> captor = ArgumentCaptor.forClass(Equipo.class);
        verify(equipoRepository).save(captor.capture());
        assertSame(equipo, captor.getValue());
        assertEquals("Rhona", equipo.getMarca());
        assertEquals("RH-18733", equipo.getModelo());
    }

    @Test
    void actualizarRestableceLosCamposOpcionalesNulos() {
        Equipo equipo = equipo();
        when(equipoRepository.findById(10)).thenReturn(Optional.of(equipo));
        prepararExistencias();
        when(equipoRepository.findByIdInstalacionAndTag(2, "TR-01")).thenReturn(Optional.of(equipo));
        when(equipoRepository.save(any(Equipo.class))).thenAnswer(invocacion -> invocacion.getArgument(0));

        EquipoResponse respuesta = equipoService.actualizar(10, datosSinOpcionales());

        assertEquals(10, respuesta.id());
        assertEquals("", respuesta.marca());
        assertEquals("", respuesta.modelo());
        assertEquals("", respuesta.numeroSerie());
        assertEquals("", respuesta.observaciones());
        assertNull(respuesta.anioFabricacion());
        assertNull(respuesta.corrienteNominalA());
        ArgumentCaptor<Equipo> captor = ArgumentCaptor.forClass(Equipo.class);
        verify(equipoRepository).save(captor.capture());
        assertSame(equipo, captor.getValue());
        assertEquals("", equipo.getMarca());
        assertEquals("", equipo.getModelo());
        assertEquals("", equipo.getNumeroSerie());
        assertEquals("", equipo.getObservaciones());
    }

    @Test
    void eliminarEncontradoBorraElEquipo() {
        Equipo equipo = equipo();
        when(equipoRepository.findById(10)).thenReturn(Optional.of(equipo));

        equipoService.eliminar(10);

        verify(equipoRepository).delete(equipo);
    }

    private void prepararExistencias() {
        when(tipoEquipoRepository.findById(1)).thenReturn(Optional.of(tipo()));
        when(instalacionRepository.findById(2)).thenReturn(Optional.of(instalacion()));
    }

    private EquipoRequest datosCompletos() {
        return new EquipoRequest(
                2,
                "TR-01",
                1,
                "Rhona",
                "RH-18733",
                "RH-18733",
                2012,
                1500.0,
                12.0,
                0.4,
                5.0,
                100.0,
                "Observaciones"
        );
    }

    private EquipoRequest datosSinOpcionales() {
        return new EquipoRequest(2, "TR-01", 1, null, null, null, null, null, null, null, null, null, null);
    }

    private Equipo equipo() {
        return Equipo.builder()
                .id(10)
                .idInstalacion(2)
                .tag("TR-01")
                .idTipoEquipo(1)
                .marca("Rhona")
                .modelo("RH-18733")
                .numeroSerie("RH-18733")
                .anioFabricacion(2012)
                .potenciaKva(1500.0)
                .tensionPrimariaKv(12.0)
                .tensionSecundariaKv(0.4)
                .corrienteNominalA(5.0)
                .maxContactosUohm(100.0)
                .observaciones("Observaciones")
                .build();
    }

    private Instalacion instalacion() {
        return Instalacion.builder()
                .id(2)
                .idUsuarioCliente(7)
                .nombre("Planta Lampa")
                .ubicacion("Sector industrial")
                .comuna("Lampa")
                .observacionesAcceso("Inducción obligatoria de 30 min")
                .build();
    }

    private TipoEquipo tipo() {
        return TipoEquipo.builder()
                .id(1)
                .nombre("Transformador")
                .clasificacion("PRIMARIO")
                .build();
    }

    private Instrumento instrumento() {
        return Instrumento.builder()
                .id(4)
                .nombre("Megóhmetro 5 kV")
                .marca("Megger")
                .modelo("MIT525")
                .numeroSerie("MIT-0045821")
                .fechaUltimaCal("2026-03-15")
                .fechaVence("2027-03-15")
                .build();
    }

    private EquipoResponse respuestaCompleta(Integer id) {
        return new EquipoResponse(
                id,
                2,
                "Planta Lampa",
                "TR-01",
                1,
                "Transformador",
                "PRIMARIO",
                "Rhona",
                "RH-18733",
                "RH-18733",
                2012,
                1500.0,
                12.0,
                0.4,
                5.0,
                100.0,
                "Observaciones"
        );
    }
}
