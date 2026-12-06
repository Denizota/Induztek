package cl.induztek.usuarios_service.service;

import cl.induztek.usuarios_service.client.RolClient;
import cl.induztek.usuarios_service.config.Seguridad;
import cl.induztek.usuarios_service.dto.ActualizarRequest;
import cl.induztek.usuarios_service.dto.CambiarContrasenaRequest;
import cl.induztek.usuarios_service.dto.LoginRequest;
import cl.induztek.usuarios_service.dto.RegistroRequest;
import cl.induztek.usuarios_service.dto.RolDto;
import cl.induztek.usuarios_service.model.Usuario;
import cl.induztek.usuarios_service.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceFlujosTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private RolClient rolClient;

    @InjectMocks
    private UsuarioService usuarioService;

    @Test
    void listarSinFiltroDevuelveUsuariosYNombreDeRol() {
        Usuario cliente = usuario(1, 4);
        Usuario sinRol = usuario(2, 99);
        when(usuarioRepository.findAllByOrderByNombreAsc()).thenReturn(List.of(cliente, sinRol));
        when(rolClient.listar()).thenReturn(List.of(rol(4, "Cliente")));

        var respuesta = usuarioService.listar(null);

        assertEquals(2, respuesta.size());
        assertEquals("Cliente", respuesta.get(0).rolNombre());
        assertEquals("", respuesta.get(1).rolNombre());
    }

    @Test
    void listarConBusquedaVaciaUsaTodosLosUsuarios() {
        when(usuarioRepository.findAllByOrderByNombreAsc()).thenReturn(List.of(usuario(1, 4)));
        when(rolClient.listar()).thenReturn(List.of(rol(4, "Cliente")));

        assertEquals(1, usuarioService.listar("   ").size());
        verify(usuarioRepository).findAllByOrderByNombreAsc();
    }

    @Test
    void listarConBusquedaFiltraPorNombreRutOCorreo() {
        when(usuarioRepository.findByNombreContainingIgnoreCaseOrRutContainingIgnoreCaseOrCorreoContainingIgnoreCaseOrderByNombreAsc(
                "ana", "ana", "ana")).thenReturn(List.of(usuario(1, 4)));
        when(rolClient.listar()).thenReturn(List.of(rol(4, "Cliente")));

        assertEquals("Ana", usuarioService.listar("ana").get(0).nombre());
        verify(usuarioRepository).findByNombreContainingIgnoreCaseOrRutContainingIgnoreCaseOrCorreoContainingIgnoreCaseOrderByNombreAsc(
                "ana", "ana", "ana");
    }

    @Test
    void listarPropagaErrorDelServicioDeRoles() {
        when(usuarioRepository.findAllByOrderByNombreAsc()).thenReturn(List.of());
        when(rolClient.listar()).thenThrow(new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE));

        comprobarError(HttpStatus.SERVICE_UNAVAILABLE, () -> usuarioService.listar(null));
    }

    @Test
    void obtenerSinRolDevuelveNombreVacio() {
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuario(1, 4)));

        assertEquals("", usuarioService.obtener(1).rolNombre());
        verify(rolClient).obtener(4);
    }

    @Test
    void obtenerNoEncontradoFalla() {
        when(usuarioRepository.findById(99)).thenReturn(Optional.empty());

        comprobarError(HttpStatus.NOT_FOUND, () -> usuarioService.obtener(99));
        verifyNoInteractions(rolClient);
    }

    @Test
    void listarPorRolDevuelveLosUsuarios() {
        when(usuarioRepository.findByIdRolOrderByNombreAsc(2)).thenReturn(List.of(usuario(1, 2)));
        when(rolClient.obtener(2)).thenReturn(rol(2, "Técnico"));

        var respuesta = usuarioService.listarPorRol(2);

        assertEquals(1, respuesta.size());
        assertEquals("Técnico", respuesta.get(0).rolNombre());
    }

    @Test
    void listarPorActivoDevuelveLosUsuariosActivos() {
        when(usuarioRepository.findByActivoOrderByNombreAsc(true)).thenReturn(List.of(usuario(1, 4)));
        when(rolClient.obtener(4)).thenReturn(rol(4, "Cliente"));

        assertTrue(usuarioService.listarPorActivo(true).get(0).activo());
    }

    @Test
    void listarPorActivoDevuelveLosUsuariosSuspendidos() {
        Usuario suspendido = usuario(1, 4);
        suspendido.setActivo(false);
        when(usuarioRepository.findByActivoOrderByNombreAsc(false)).thenReturn(List.of(suspendido));
        when(rolClient.obtener(4)).thenReturn(rol(4, "Cliente"));

        assertFalse(usuarioService.listarPorActivo(false).get(0).activo());
    }

    @Test
    void registrarRechazaRutNulo() {
        comprobarError(HttpStatus.BAD_REQUEST,
                () -> usuarioService.registrar(registro(null, "Ana", null, "clave123", null)));
        verifyNoInteractions(usuarioRepository, rolClient);
    }

    @Test
    void registrarRechazaNombreVacio() {
        comprobarError(HttpStatus.BAD_REQUEST,
                () -> usuarioService.registrar(registro("12.345.678-5", "  ", null, "clave123", null)));
        verifyNoInteractions(usuarioRepository, rolClient);
    }

    @Test
    void registrarRechazaContrasenaNula() {
        comprobarError(HttpStatus.BAD_REQUEST,
                () -> usuarioService.registrar(registro("12.345.678-5", "Ana", null, null, null)));
        verifyNoInteractions(usuarioRepository, rolClient);
    }

    @Test
    void registrarRechazaContrasenaCorta() {
        comprobarError(HttpStatus.BAD_REQUEST,
                () -> usuarioService.registrar(registro("12.345.678-5", "Ana", null, "12345", null)));
        verifyNoInteractions(usuarioRepository, rolClient);
    }

    @Test
    void registrarRechazaRutDuplicado() {
        when(usuarioRepository.existsByRut("12.345.678-5")).thenReturn(true);

        comprobarError(HttpStatus.CONFLICT,
                () -> usuarioService.registrar(registro("12.345.678-5", "Ana", "ana@ejemplo.cl", "clave123", 4)));
        verify(usuarioRepository, never()).existsByCorreo(any());
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void registrarRechazaCorreoDuplicado() {
        when(usuarioRepository.existsByRut("12.345.678-5")).thenReturn(false);
        when(usuarioRepository.existsByCorreo("ana@ejemplo.cl")).thenReturn(true);

        comprobarError(HttpStatus.CONFLICT,
                () -> usuarioService.registrar(registro("12.345.678-5", "Ana", "ana@ejemplo.cl", "clave123", 4)));
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void registrarRechazaRolInexistente() {
        when(usuarioRepository.existsByRut("12.345.678-5")).thenReturn(false);
        when(rolClient.obtener(4)).thenReturn(null);

        comprobarError(HttpStatus.BAD_REQUEST,
                () -> usuarioService.registrar(registro("12.345.678-5", "Ana", null, "clave123", 4)));
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void registrarUsaRolPorDefectoYNormalizaValoresOpcionales() {
        RegistroRequest datos = registro("12.345.678-5", "Ana", "   ", "clave123", null);
        when(usuarioRepository.existsByRut(datos.rut())).thenReturn(false);
        when(rolClient.obtener(4)).thenReturn(rol(4, "Cliente")).thenReturn(null);
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocacion -> {
            Usuario guardado = invocacion.getArgument(0);
            guardado.setId(1);
            return guardado;
        });

        var respuesta = usuarioService.registrar(datos);

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        Usuario guardado = captor.getValue();
        assertEquals(4, respuesta.idRol());
        assertEquals("", respuesta.rolNombre());
        assertNull(respuesta.correo());
        assertEquals("", respuesta.telefono());
        assertEquals("", respuesta.cargo());
        assertEquals("", respuesta.giro());
        assertTrue(respuesta.activo());
        assertTrue(Seguridad.verificar("clave123", guardado.getPasswordHash()));
    }

    @Test
    void iniciarSesionRechazaContrasenaNula() {
        comprobarError(HttpStatus.BAD_REQUEST,
                () -> usuarioService.iniciarSesion(new LoginRequest("ana@ejemplo.cl", null)));
        verifyNoInteractions(usuarioRepository, rolClient);
    }

    @Test
    void iniciarSesionRechazaCorreoInexistente() {
        when(usuarioRepository.findByCorreo("ana@ejemplo.cl")).thenReturn(Optional.empty());

        comprobarError(HttpStatus.UNAUTHORIZED,
                () -> usuarioService.iniciarSesion(new LoginRequest("ana@ejemplo.cl", "clave123")));
        verifyNoInteractions(rolClient);
    }

    @Test
    void iniciarSesionRechazaUsuarioSinHash() {
        when(usuarioRepository.findByCorreo("ana@ejemplo.cl")).thenReturn(Optional.of(usuario(1, 4)));

        comprobarError(HttpStatus.UNAUTHORIZED,
                () -> usuarioService.iniciarSesion(new LoginRequest("ana@ejemplo.cl", "clave123")));
        verifyNoInteractions(rolClient);
    }

    @Test
    void iniciarSesionRechazaContrasenaIncorrecta() {
        Usuario usuario = usuario(1, 4);
        usuario.setPasswordHash(Seguridad.hashear("otraclave"));
        when(usuarioRepository.findByCorreo("ana@ejemplo.cl")).thenReturn(Optional.of(usuario));

        comprobarError(HttpStatus.UNAUTHORIZED,
                () -> usuarioService.iniciarSesion(new LoginRequest("ana@ejemplo.cl", "clave123")));
        verifyNoInteractions(rolClient);
    }

    @Test
    void iniciarSesionRechazaCuentaSuspendida() {
        Usuario usuario = usuario(1, 4);
        usuario.setPasswordHash(Seguridad.hashear("clave123"));
        usuario.setActivo(false);
        when(usuarioRepository.findByCorreo("ana@ejemplo.cl")).thenReturn(Optional.of(usuario));

        comprobarError(HttpStatus.FORBIDDEN,
                () -> usuarioService.iniciarSesion(new LoginRequest("ana@ejemplo.cl", "clave123")));
        verifyNoInteractions(rolClient);
    }

    @Test
    void iniciarSesionValidoDevuelveElUsuario() {
        Usuario usuario = usuario(1, 4);
        usuario.setPasswordHash(Seguridad.hashear("clave123"));
        when(usuarioRepository.findByCorreo("ana@ejemplo.cl")).thenReturn(Optional.of(usuario));
        when(rolClient.obtener(4)).thenReturn(rol(4, "Cliente"));

        var respuesta = usuarioService.iniciarSesion(new LoginRequest("ana@ejemplo.cl", "clave123"));

        assertEquals(1, respuesta.id());
        assertEquals("Cliente", respuesta.rolNombre());
    }

    @Test
    void actualizarRechazaNombreNulo() {
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuario(1, 4)));

        comprobarError(HttpStatus.BAD_REQUEST,
                () -> usuarioService.actualizar(1, actualizacion(null, null, null)));
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void actualizarRechazaCorreoDuplicado() {
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuario(1, 4)));
        when(usuarioRepository.existsByCorreoAndIdNot("otro@ejemplo.cl", 1)).thenReturn(true);

        comprobarError(HttpStatus.CONFLICT,
                () -> usuarioService.actualizar(1, actualizacion("Ana", "otro@ejemplo.cl", null)));
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void actualizarRechazaRolInexistente() {
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuario(1, 4)));
        when(rolClient.obtener(7)).thenReturn(null);

        comprobarError(HttpStatus.BAD_REQUEST,
                () -> usuarioService.actualizar(1, actualizacion("Ana", null, 7)));
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void actualizarGuardaTodosLosDatos() {
        Usuario usuario = usuario(1, 4);
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuario));
        when(usuarioRepository.existsByCorreoAndIdNot("ana.nueva@ejemplo.cl", 1)).thenReturn(false);
        when(rolClient.obtener(2)).thenReturn(rol(2, "Técnico"));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocacion -> invocacion.getArgument(0));

        var respuesta = usuarioService.actualizar(1,
                actualizacion("Ana Nueva", "ana.nueva@ejemplo.cl", 2));

        assertEquals("Ana Nueva", respuesta.nombre());
        assertEquals("ana.nueva@ejemplo.cl", respuesta.correo());
        assertEquals("999", respuesta.telefono());
        assertEquals(2, respuesta.idRol());
        assertEquals("Técnico", respuesta.rolNombre());
        assertEquals(2, respuesta.idEmpresa());
        assertEquals("Supervisor", respuesta.cargo());
        assertEquals("Minería", respuesta.giro());
        assertEquals("Nueva bio", respuesta.bio());
        assertEquals("Media tensión", respuesta.especialidades());
        assertEquals("Ingeniero eléctrico", respuesta.formacion());
        assertEquals("SEC clase A", respuesta.certificaciones());
        assertEquals(2022, respuesta.desde());
        assertEquals(5, respuesta.calificacion());
        verify(usuarioRepository).save(usuario);
    }

    @Test
    void actualizarNormalizaDatosOpcionalesNulos() {
        Usuario usuario = usuario(1, 4);
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuario));
        when(rolClient.obtener(4)).thenReturn(rol(4, "Cliente"));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocacion -> invocacion.getArgument(0));

        var respuesta = usuarioService.actualizar(1, actualizacionMinima("Ana"));

        assertNull(respuesta.correo());
        assertEquals("", respuesta.telefono());
        assertEquals(4, respuesta.idRol());
        assertNull(respuesta.idEmpresa());
        assertEquals("", respuesta.cargo());
        assertEquals("", respuesta.giro());
        assertEquals("", respuesta.bio());
        assertEquals("", respuesta.especialidades());
        assertEquals("", respuesta.formacion());
        assertEquals("", respuesta.certificaciones());
        assertNull(respuesta.desde());
        assertNull(respuesta.calificacion());
        verify(usuarioRepository).save(usuario);
    }

    @Test
    void cambiarContrasenaRechazaUsuarioSinHash() {
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuario(1, 4)));

        comprobarError(HttpStatus.UNAUTHORIZED,
                () -> usuarioService.cambiarContrasena(1, new CambiarContrasenaRequest("clave123", "nueva123")));
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void cambiarContrasenaRechazaContrasenaActualIncorrecta() {
        Usuario usuario = usuario(1, 4);
        usuario.setPasswordHash(Seguridad.hashear("otraclave"));
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuario));

        comprobarError(HttpStatus.UNAUTHORIZED,
                () -> usuarioService.cambiarContrasena(1, new CambiarContrasenaRequest("clave123", "nueva123")));
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void cambiarContrasenaRechazaNuevaContrasenaNula() {
        Usuario usuario = usuario(1, 4);
        usuario.setPasswordHash(Seguridad.hashear("clave123"));
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuario));

        comprobarError(HttpStatus.BAD_REQUEST,
                () -> usuarioService.cambiarContrasena(1, new CambiarContrasenaRequest("clave123", null)));
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void cambiarContrasenaRechazaNuevaContrasenaCorta() {
        Usuario usuario = usuario(1, 4);
        usuario.setPasswordHash(Seguridad.hashear("clave123"));
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuario));

        comprobarError(HttpStatus.BAD_REQUEST,
                () -> usuarioService.cambiarContrasena(1, new CambiarContrasenaRequest("clave123", "12345")));
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void cambiarContrasenaGuardaElNuevoHash() {
        Usuario usuario = usuario(1, 4);
        String hashAnterior = Seguridad.hashear("clave123");
        usuario.setPasswordHash(hashAnterior);
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuario));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocacion -> invocacion.getArgument(0));

        usuarioService.cambiarContrasena(1, new CambiarContrasenaRequest("clave123", "nueva123"));

        verify(usuarioRepository).save(usuario);
        assertNotEquals(hashAnterior, usuario.getPasswordHash());
        assertTrue(Seguridad.verificar("nueva123", usuario.getPasswordHash()));
    }

    @Test
    void marcarActivoRechazaValorNulo() {
        comprobarError(HttpStatus.BAD_REQUEST, () -> usuarioService.marcarActivo(1, null));
        verifyNoInteractions(usuarioRepository, rolClient);
    }

    @Test
    void marcarActivoSuspendeLaCuenta() {
        Usuario usuario = usuario(1, 4);
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuario));
        when(rolClient.obtener(4)).thenReturn(rol(4, "Cliente"));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocacion -> invocacion.getArgument(0));

        assertFalse(usuarioService.marcarActivo(1, false).activo());
        verify(usuarioRepository).save(usuario);
    }

    @Test
    void marcarActivoReactivaLaCuenta() {
        Usuario usuario = usuario(1, 4);
        usuario.setActivo(false);
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuario));
        when(rolClient.obtener(4)).thenReturn(rol(4, "Cliente"));
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocacion -> invocacion.getArgument(0));

        assertTrue(usuarioService.marcarActivo(1, true).activo());
        verify(usuarioRepository).save(usuario);
    }

    @Test
    void marcarActivoNoEncontradoFalla() {
        when(usuarioRepository.findById(99)).thenReturn(Optional.empty());

        comprobarError(HttpStatus.NOT_FOUND, () -> usuarioService.marcarActivo(99, true));
        verifyNoInteractions(rolClient);
    }

    @Test
    void eliminarUsuarioExistente() {
        Usuario usuario = usuario(1, 4);
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuario));

        usuarioService.eliminar(1);

        verify(usuarioRepository).delete(usuario);
    }

    @Test
    void eliminarUsuarioInexistenteFalla() {
        when(usuarioRepository.findById(99)).thenReturn(Optional.empty());

        comprobarError(HttpStatus.NOT_FOUND, () -> usuarioService.eliminar(99));
        verify(usuarioRepository, never()).delete(any());
    }

    private Usuario usuario(Integer id, Integer idRol) {
        return Usuario.builder()
                .id(id)
                .idRol(idRol)
                .rut("12.345.678-5")
                .nombre("Ana")
                .correo("ana@ejemplo.cl")
                .telefono("912345678")
                .activo(true)
                .idEmpresa(1)
                .cargo("Técnica")
                .giro("Salud")
                .bio("Bio")
                .especialidades("Eléctrica")
                .formacion("Técnico")
                .certificaciones("SEC")
                .desde(2020)
                .calificacion(4)
                .build();
    }

    private RolDto rol(Integer id, String nombre) {
        return new RolDto(id, "ROL", nombre);
    }

    private RegistroRequest registro(String rut, String nombre, String correo, String contrasena, Integer idRol) {
        return new RegistroRequest(rut, nombre, correo, contrasena, null, idRol, null, null, null);
    }

    private ActualizarRequest actualizacion(String nombre, String correo, Integer idRol) {
        return new ActualizarRequest(nombre, correo, "999", idRol, 2, "Supervisor", "Minería",
                "Nueva bio", "Media tensión", "Ingeniero eléctrico", "SEC clase A", 2022, 5);
    }

    private ActualizarRequest actualizacionMinima(String nombre) {
        return new ActualizarRequest(nombre, null, null, null, null, null, null,
                null, null, null, null, null, null);
    }

    private void comprobarError(HttpStatus estado, Runnable accion) {
        ResponseStatusException error = assertThrows(ResponseStatusException.class, accion::run);
        assertEquals(estado, error.getStatusCode());
    }
}
