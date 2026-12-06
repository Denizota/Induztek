package cl.induztek.roles_service.config;

import cl.induztek.roles_service.model.Rol;
import cl.induztek.roles_service.repository.RolRepository;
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
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DatosInicialesTest {

    @Mock
    private RolRepository rolRepository;

    @InjectMocks
    private DatosIniciales datosIniciales;

    @Captor
    private ArgumentCaptor<List<Rol>> rolesCaptor;

    @Test
    void runCreaLosCuatroRolesInicialesCuandoElRepositorioEstaVacio() {
        when(rolRepository.count()).thenReturn(0L);

        datosIniciales.run();

        verify(rolRepository).count();
        verify(rolRepository).saveAll(rolesCaptor.capture());
        List<Rol> roles = rolesCaptor.getValue();
        assertEquals(4, roles.size());
        assertEquals(List.of(1, 2, 3, 4), roles.stream().map(Rol::getId).toList());
        assertEquals(
                List.of("TECNICO", "INGENIERO", "JEFE_TECNICO", "CLIENTE"),
                roles.stream().map(Rol::getCodigo).toList()
        );
        assertEquals(
                List.of("Técnico de terreno", "Ingeniero en pruebas", "Jefe técnico", "Cliente / Visitante"),
                roles.stream().map(Rol::getNombre).toList()
        );
    }

    @Test
    void runNoCreaRolesCuandoElRepositorioTieneDatos() {
        when(rolRepository.count()).thenReturn(2L);

        datosIniciales.run();

        verify(rolRepository).count();
        verify(rolRepository, never()).saveAll(anyList());
    }
}
