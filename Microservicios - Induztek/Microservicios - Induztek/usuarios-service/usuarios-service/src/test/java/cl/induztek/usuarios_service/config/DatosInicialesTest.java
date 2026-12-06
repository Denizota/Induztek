package cl.induztek.usuarios_service.config;

import cl.induztek.usuarios_service.model.Usuario;
import cl.induztek.usuarios_service.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DatosInicialesTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private DatosIniciales datosIniciales;

    @Captor
    private ArgumentCaptor<List<Usuario>> usuariosCaptor;

    @Test
    void runConUsuariosExistentesNoHaceCambios() {
        when(usuarioRepository.count()).thenReturn(2L);

        datosIniciales.run("argumento");

        verify(usuarioRepository, never()).saveAll(anyList());
        verify(usuarioRepository, never()).findById(anyInt());
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void runCargaEmpresasPersonasYCompletaPerfiles() {
        Map<Integer, Usuario> porId = new HashMap<>();
        when(usuarioRepository.count()).thenReturn(0L);
        when(usuarioRepository.saveAll(anyList())).thenAnswer(invocacion -> {
            List<Usuario> usuarios = invocacion.getArgument(0);
            for (int indice = 0; indice < usuarios.size(); indice++) {
                Usuario usuario = usuarios.get(indice);
                usuario.setId(indice + 1);
                porId.put(usuario.getId(), usuario);
            }
            return usuarios;
        });
        when(usuarioRepository.findById(anyInt())).thenAnswer(invocacion -> {
            Integer id = invocacion.getArgument(0);
            return Optional.of(porId.get(id));
        });
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocacion -> invocacion.getArgument(0));

        datosIniciales.run();

        verify(usuarioRepository).saveAll(usuariosCaptor.capture());
        List<Usuario> guardados = usuariosCaptor.getValue();
        assertEquals(19, guardados.size());
        assertEquals(1, guardados.get(0).getId());
        assertEquals(4, guardados.get(0).getIdRol());
        assertEquals("Agroindustria", guardados.get(0).getGiro());
        assertNull(guardados.get(0).getCorreo());
        assertNull(guardados.get(0).getPasswordHash());
        assertTrue(guardados.get(0).getActivo());

        for (int indice = 6; indice < guardados.size(); indice++) {
            assertNotNull(guardados.get(indice).getPasswordHash());
            assertTrue(guardados.get(indice).getActivo());
        }
        assertEquals(2, guardados.get(6).getIdRol());
        assertEquals("tperalta@induztek.ejemplo", guardados.get(6).getCorreo());
        assertTrue(Seguridad.verificar("Induztek2026", guardados.get(6).getPasswordHash()));

        Usuario victor = porId.get(9);
        assertEquals(1, victor.getIdEmpresa());
        assertEquals("Jefe de Planta", victor.getCargo());
        assertEquals(2021, victor.getDesde());
        assertEquals(4, victor.getCalificacion());

        Usuario marcela = porId.get(17);
        assertEquals(1, marcela.getIdEmpresa());
        assertEquals("Jefa de Mantenimiento", marcela.getCargo());

        Usuario tomas = porId.get(18);
        assertEquals(4, tomas.getIdEmpresa());
        assertEquals("Supervisor Eléctrico", tomas.getCargo());

        Usuario patricio = porId.get(19);
        assertEquals(3, patricio.getIdEmpresa());
        assertEquals("Jefe de Mantenimiento Eléctrico", patricio.getCargo());

        Usuario thomas = porId.get(7);
        assertEquals("Transformadores, Celdas MT, Reles, Interruptores", thomas.getEspecialidades());
        assertEquals("Técnico en electricidad industrial", thomas.getFormacion());
        assertEquals("SEC clase B", thomas.getCertificaciones());
        assertEquals(2019, thomas.getDesde());
        assertEquals(5, thomas.getCalificacion());

        Usuario joaquin = porId.get(8);
        assertEquals("Transformadores, Reles, Mediciones parciales", joaquin.getEspecialidades());
        assertEquals("Ingeniero eléctrico, mención potencia", joaquin.getFormacion());
        assertEquals("SEC clase A", joaquin.getCertificaciones());
        assertEquals(2016, joaquin.getDesde());
        assertEquals(5, joaquin.getCalificacion());

        verify(usuarioRepository).save(victor);
        verify(usuarioRepository).save(marcela);
        verify(usuarioRepository).save(tomas);
        verify(usuarioRepository).save(patricio);
        verify(usuarioRepository).save(thomas);
        verify(usuarioRepository).save(joaquin);
        verify(usuarioRepository, times(6)).save(any(Usuario.class));
    }
}
