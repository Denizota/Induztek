package cl.induztek.equipos_service.config;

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
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DatosInicialesTest {

    @Mock
    private InstalacionRepository instalacionRepository;

    @Mock
    private TipoEquipoRepository tipoEquipoRepository;

    @Mock
    private EquipoRepository equipoRepository;

    @Mock
    private InstrumentoRepository instrumentoRepository;

    @Captor
    private ArgumentCaptor<List<Instalacion>> instalacionesCaptor;

    @Captor
    private ArgumentCaptor<List<TipoEquipo>> tiposCaptor;

    @Captor
    private ArgumentCaptor<List<Equipo>> equiposCaptor;

    @Captor
    private ArgumentCaptor<List<Instrumento>> instrumentosCaptor;

    @InjectMocks
    private DatosIniciales datosIniciales;

    @Test
    void runConDatosVaciosGuardaTodasLasSemillas() {
        when(instalacionRepository.count()).thenReturn(0L);

        datosIniciales.run();

        verify(instalacionRepository).count();
        verify(instalacionRepository).saveAll(instalacionesCaptor.capture());
        verify(tipoEquipoRepository).saveAll(tiposCaptor.capture());
        verify(equipoRepository).saveAll(equiposCaptor.capture());
        verify(instrumentoRepository).saveAll(instrumentosCaptor.capture());

        List<Instalacion> instalaciones = instalacionesCaptor.getValue();
        assertEquals(6, instalaciones.size());
        assertEquals(List.of(1, 2, 3, 4, 5, 6),
                instalaciones.stream().map(Instalacion::getIdUsuarioCliente).toList());
        assertEquals(List.of("Planta Lampa", "Planta Elevadora Sur", "Faena Til Til",
                        "Edificio Clínico", "Planta Molienda", "Site Huechuraba"),
                instalaciones.stream().map(Instalacion::getNombre).toList());
        assertEquals(List.of("Sector industrial", "Sector rural poniente", "Acceso por Ruta 5 Norte",
                        "Zona urbana", "Sector precordillera", "Parque empresarial"),
                instalaciones.stream().map(Instalacion::getUbicacion).toList());
        assertEquals(List.of("Lampa", "San Bernardo", "Til Til", "La Florida", "Puente Alto", "Huechuraba"),
                instalaciones.stream().map(Instalacion::getComuna).toList());
        assertEquals(List.of("Inducción obligatoria de 30 min", "Sala eléctrica subterránea, sin señal",
                        "Sin señal en toda la faena", "Cortes solo domingos 06:00-10:00",
                        "Uso obligatorio de respirador", "Acompañamiento permanente del cliente"),
                instalaciones.stream().map(Instalacion::getObservacionesAcceso).toList());

        List<TipoEquipo> tipos = tiposCaptor.getValue();
        assertEquals(5, tipos.size());
        assertEquals(List.of(1, 2, 3, 4, 5), tipos.stream().map(TipoEquipo::getId).toList());
        assertEquals(List.of("Transformador", "Interruptor", "Celda MT", "Cable de poder",
                        "Relé de protección"),
                tipos.stream().map(TipoEquipo::getNombre).toList());
        assertEquals(List.of("PRIMARIO", "PRIMARIO", "PRIMARIO", "PRIMARIO", "SECUNDARIO"),
                tipos.stream().map(TipoEquipo::getClasificacion).toList());

        List<Equipo> equipos = equiposCaptor.getValue();
        assertEquals(8, equipos.size());
        assertEquals(List.of(1, 1, 2, 4, 3, 5, 6, 3),
                equipos.stream().map(Equipo::getIdInstalacion).toList());
        assertEquals(List.of("TR-01", "TR-02", "TR-A", "CEL-MT-03", "INT-52-1",
                        "REL-50/51-A", "CAB-MT-02", "TR-SS-01"),
                equipos.stream().map(Equipo::getTag).toList());
        assertEquals(List.of(1, 1, 1, 3, 2, 5, 4, 1),
                equipos.stream().map(Equipo::getIdTipoEquipo).toList());
        assertEquals(List.of("Rhona", "Rhona", "Tusan", "Ormazabal", "Schneider", "SEL", "Nexans", "ABB"),
                equipos.stream().map(Equipo::getMarca).toList());
        assertEquals(List.of("RH-18733", "RH-21904", "TS-5521", "OR-77812", "SE-449021",
                        "SEL-751-30219", "NX-2201-B", "ABB-1180442"),
                equipos.stream().map(Equipo::getNumeroSerie).toList());
        assertEquals(List.of(2012, 2017, 2009, 2018, 2015, 2020, 2019, 2011),
                equipos.stream().map(Equipo::getAnioFabricacion).toList());
        assertEquals(Arrays.asList(1500.0, 1000.0, 2500.0, null, null, null, null, 5000.0),
                equipos.stream().map(Equipo::getPotenciaKva).toList());
        assertEquals(Arrays.asList(12.0, 12.0, 23.0, 12.0, 23.0, null, 15.0, 23.0),
                equipos.stream().map(Equipo::getTensionPrimariaKv).toList());
        assertEquals(Arrays.asList(0.4, 0.4, 0.4, null, null, null, null, 6.6),
                equipos.stream().map(Equipo::getTensionSecundariaKv).toList());
        assertEquals(Arrays.asList(null, null, null, 630.0, 1250.0, null, null, null),
                equipos.stream().map(Equipo::getCorrienteNominalA).toList());
        assertEquals(Arrays.asList(null, null, null, 60.0, 45.0, null, null, null),
                equipos.stream().map(Equipo::getMaxContactosUohm).toList());
        assertEquals(List.of("", "", "", "", "", "Sobrecorriente, ajuste 5 A", "3x240 mm², 180 m", ""),
                equipos.stream().map(Equipo::getObservaciones).toList());
        assertEquals(equipos.stream().map(Equipo::getNumeroSerie).toList(),
                equipos.stream().map(Equipo::getModelo).toList());

        List<Instrumento> instrumentos = instrumentosCaptor.getValue();
        assertEquals(5, instrumentos.size());
        assertEquals(List.of("Megóhmetro 5 kV", "Megóhmetro 10 kV", "Medidor de relación (TTR)",
                        "Micro-ohmímetro", "Equipo de inyección secundaria"),
                instrumentos.stream().map(Instrumento::getNombre).toList());
        assertEquals(List.of("Megger", "Megger", "Megger", "Megger", "Omicron"),
                instrumentos.stream().map(Instrumento::getMarca).toList());
        assertEquals(List.of("MIT525", "MIT1025", "TTR300", "DLRO10X", "CMC 356"),
                instrumentos.stream().map(Instrumento::getModelo).toList());
        assertEquals(List.of("MIT-0045821", "MIT-0071233", "TTR-30044", "DLR-10882", "CMC-HB411"),
                instrumentos.stream().map(Instrumento::getNumeroSerie).toList());
        assertEquals(List.of("2026-03-15", "2025-10-10", "2026-06-02", "2026-08-20", "2026-01-05"),
                instrumentos.stream().map(Instrumento::getFechaUltimaCal).toList());
        assertEquals(List.of("2027-03-15", "2026-10-10", "2027-06-02", "2027-08-20", "2027-01-05"),
                instrumentos.stream().map(Instrumento::getFechaVence).toList());
    }

    @Test
    void runConInstalacionesExistentesNoVuelveAGuardar() {
        when(instalacionRepository.count()).thenReturn(2L);

        datosIniciales.run("argumento");

        verify(instalacionRepository).count();
        verifyNoMoreInteractions(instalacionRepository);
        verifyNoInteractions(tipoEquipoRepository, equipoRepository, instrumentoRepository);
    }
}
