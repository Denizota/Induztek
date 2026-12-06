package cl.induztek.protocolos_service.service;

import cl.induztek.protocolos_service.config.DatosIniciales;
import cl.induztek.protocolos_service.model.TipoEquipoPrueba;
import cl.induztek.protocolos_service.model.TipoPrueba;
import cl.induztek.protocolos_service.repository.TipoEquipoPruebaRepository;
import cl.induztek.protocolos_service.repository.TipoPruebaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DatosInicialesTest {

    @Mock
    private TipoPruebaRepository tipoPruebaRepository;
    @Mock
    private TipoEquipoPruebaRepository tipoEquipoPruebaRepository;
    @Captor
    private ArgumentCaptor<List<TipoPrueba>> tiposCaptor;
    @Captor
    private ArgumentCaptor<List<TipoEquipoPrueba>> relacionesCaptor;
    @InjectMocks
    private DatosIniciales datosIniciales;

    @Test
    void runConTiposExistentesNoCargaDatos() {
        when(tipoPruebaRepository.count()).thenReturn(2L);

        datosIniciales.run();

        verify(tipoPruebaRepository).count();
        verify(tipoPruebaRepository, never()).saveAll(anyList());
        verifyNoInteractions(tipoEquipoPruebaRepository);
    }

    @Test
    void runSinDatosGuardaLosTiposYLasRelaciones() {
        when(tipoPruebaRepository.count()).thenReturn(0L);

        datosIniciales.run("perfil");

        verify(tipoPruebaRepository).saveAll(tiposCaptor.capture());
        List<TipoPrueba> tipos = tiposCaptor.getValue();
        assertEquals(5, tipos.size());
        assertTipo(tipos.get(0), 1, "AISLACION", "Resistencia de aislación");
        assertTipo(tipos.get(1), 2, "TTR", "Relación de transformación");
        assertTipo(tipos.get(2), 3, "DEVANADOS", "Resistencia de devanados");
        assertTipo(tipos.get(3), 4, "CONTACTOS", "Resistencia de contactos");
        assertTipo(tipos.get(4), 5, "OPERACION_RELE", "Prueba de operación (inyección secundaria)");

        verify(tipoEquipoPruebaRepository).saveAll(relacionesCaptor.capture());
        List<TipoEquipoPrueba> relaciones = relacionesCaptor.getValue();
        assertEquals(9, relaciones.size());
        Integer[][] esperadas = {
                {1, 1}, {1, 2}, {1, 3}, {2, 1}, {2, 4},
                {3, 1}, {3, 4}, {4, 1}, {5, 5}
        };
        for (int i = 0; i < esperadas.length; i++) {
            assertEquals(esperadas[i][0], relaciones.get(i).getId().getIdTipoEquipo());
            assertEquals(esperadas[i][1], relaciones.get(i).getId().getIdTipoPrueba());
        }
    }

    private void assertTipo(TipoPrueba tipo, Integer id, String codigo, String nombre) {
        assertEquals(id, tipo.getId());
        assertEquals(codigo, tipo.getCodigo());
        assertEquals(nombre, tipo.getNombre());
    }
}
