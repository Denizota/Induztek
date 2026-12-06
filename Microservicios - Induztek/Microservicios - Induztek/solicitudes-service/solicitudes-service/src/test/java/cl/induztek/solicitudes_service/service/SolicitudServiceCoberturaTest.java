package cl.induztek.solicitudes_service.service;

import cl.induztek.solicitudes_service.config.Seguridad;
import cl.induztek.solicitudes_service.dto.SolicitudRequest;
import cl.induztek.solicitudes_service.dto.SolicitudResponse;
import cl.induztek.solicitudes_service.model.SolicitudAcceso;
import cl.induztek.solicitudes_service.repository.SolicitudAccesoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SolicitudServiceCoberturaTest {

    @Mock
    private SolicitudAccesoRepository solicitudRepository;

    @InjectMocks
    private SolicitudService solicitudService;

    private final BCryptPasswordEncoder cifrador = new BCryptPasswordEncoder();

    private SolicitudAcceso solicitud;

    @BeforeEach
    void prepararSolicitud() {
        solicitud = SolicitudAcceso.builder()
                .id(1)
                .nombre("Ana")
                .apellido("Pérez")
                .pais("Chile")
                .ciudad("Santiago")
                .correo("ana@ejemplo.cl")
                .passwordHash("hash-previo")
                .justificacion("Necesito acceso")
                .estado("PENDIENTE")
                .tipo("CAMBIO")
                .idUsuario(7)
                .campo("area")
                .valor("Urgencia")
                .build();
    }

    @Test
    void listarPorEstadoYTipoDevuelveLaSolicitud() {
        when(solicitudRepository.findByEstadoAndTipoOrderByIdAsc("PENDIENTE", "CAMBIO"))
                .thenReturn(List.of(solicitud));

        assertEquals(List.of(respuestaEsperada()), solicitudService.listar("PENDIENTE", "CAMBIO"));
    }

    @Test
    void listarPorEstadoCuandoTipoEsNulo() {
        when(solicitudRepository.findByEstadoOrderByIdAsc("PENDIENTE"))
                .thenReturn(List.of(solicitud));

        assertEquals(List.of(respuestaEsperada()), solicitudService.listar("PENDIENTE", null));
    }

    @Test
    void listarPorEstadoCuandoTipoEsBlanco() {
        when(solicitudRepository.findByEstadoOrderByIdAsc("PENDIENTE"))
                .thenReturn(List.of(solicitud));

        assertEquals(List.of(respuestaEsperada()), solicitudService.listar("PENDIENTE", "   "));
    }

    @Test
    void listarPorTipoCuandoEstadoEsNulo() {
        when(solicitudRepository.findByTipoOrderByIdAsc("CAMBIO"))
                .thenReturn(List.of(solicitud));

        assertEquals(List.of(respuestaEsperada()), solicitudService.listar(null, "CAMBIO"));
    }

    @Test
    void listarPorTipoCuandoEstadoEsBlanco() {
        when(solicitudRepository.findByTipoOrderByIdAsc("CAMBIO"))
                .thenReturn(List.of(solicitud));

        assertEquals(List.of(respuestaEsperada()), solicitudService.listar("   ", "CAMBIO"));
    }

    @Test
    void listarSinFiltrosCuandoAmbosSonNulos() {
        when(solicitudRepository.findAll()).thenReturn(List.of(solicitud));

        assertEquals(List.of(respuestaEsperada()), solicitudService.listar(null, null));
    }

    @Test
    void listarSinFiltrosCuandoAmbosSonBlancos() {
        when(solicitudRepository.findAll()).thenReturn(List.of(solicitud));

        assertEquals(List.of(respuestaEsperada()), solicitudService.listar(" ", "\t"));
    }

    @Test
    void listarDevuelveUnaListaVacia() {
        when(solicitudRepository.findAll()).thenReturn(List.of());

        assertTrue(solicitudService.listar(null, null).isEmpty());
    }

    @Test
    void obtenerDevuelveTodosLosDatos() {
        when(solicitudRepository.findById(1)).thenReturn(Optional.of(solicitud));

        assertEquals(respuestaEsperada(), solicitudService.obtener(1));
    }

    @Test
    void obtenerFallaCuandoLaSolicitudNoExiste() {
        when(solicitudRepository.findById(99)).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> solicitudService.obtener(99)
        );

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        assertEquals("Solicitud no encontrada", error.getReason());
    }

    @Test
    void pendientesCuentaLasSolicitudesPendientes() {
        when(solicitudRepository.countByEstado("PENDIENTE")).thenReturn(4L);

        assertEquals(4L, solicitudService.pendientes());
        verify(solicitudRepository).countByEstado("PENDIENTE");
    }

    @Test
    void crearRechazaNombreNulo() {
        afirmarErrorDeCreacion(
                conDatos(null, "Pérez", "ana@ejemplo.cl", "clave123", "Necesito acceso", "INGRESO"),
                "Nombre, apellido y correo son obligatorios"
        );
    }

    @Test
    void crearRechazaNombreBlanco() {
        afirmarErrorDeCreacion(
                conDatos("   ", "Pérez", "ana@ejemplo.cl", "clave123", "Necesito acceso", "INGRESO"),
                "Nombre, apellido y correo son obligatorios"
        );
    }

    @Test
    void crearRechazaApellidoNulo() {
        afirmarErrorDeCreacion(
                conDatos("Ana", null, "ana@ejemplo.cl", "clave123", "Necesito acceso", "INGRESO"),
                "Nombre, apellido y correo son obligatorios"
        );
    }

    @Test
    void crearRechazaApellidoBlanco() {
        afirmarErrorDeCreacion(
                conDatos("Ana", "\t", "ana@ejemplo.cl", "clave123", "Necesito acceso", "INGRESO"),
                "Nombre, apellido y correo son obligatorios"
        );
    }

    @Test
    void crearRechazaCorreoNulo() {
        afirmarErrorDeCreacion(
                conDatos("Ana", "Pérez", null, "clave123", "Necesito acceso", "INGRESO"),
                "Nombre, apellido y correo son obligatorios"
        );
    }

    @Test
    void crearRechazaCorreoBlanco() {
        afirmarErrorDeCreacion(
                conDatos("Ana", "Pérez", "   ", "clave123", "Necesito acceso", "INGRESO"),
                "Nombre, apellido y correo son obligatorios"
        );
    }

    @Test
    void crearRechazaJustificacionNula() {
        afirmarErrorDeCreacion(
                conDatos("Ana", "Pérez", "ana@ejemplo.cl", "clave123", null, "INGRESO"),
                "La solicitud necesita una justificación"
        );
    }

    @Test
    void crearRechazaJustificacionBlanca() {
        afirmarErrorDeCreacion(
                conDatos("Ana", "Pérez", "ana@ejemplo.cl", "clave123", "   ", "INGRESO"),
                "La solicitud necesita una justificación"
        );
    }

    @Test
    void crearRechazaUnTipoInexistente() {
        afirmarErrorDeCreacion(
                conDatos("Ana", "Pérez", "ana@ejemplo.cl", "clave123", "Necesito acceso", "OTRO"),
                "El tipo de solicitud no existe"
        );
    }

    @Test
    void crearIngresoRechazaContrasenaNula() {
        afirmarErrorDeCreacion(
                conDatos("Ana", "Pérez", "ana@ejemplo.cl", null, "Necesito acceso", "INGRESO"),
                "La contraseña debe tener mínimo 6 caracteres"
        );
    }

    @Test
    void crearIngresoRechazaContrasenaCorta() {
        afirmarErrorDeCreacion(
                conDatos("Ana", "Pérez", "ana@ejemplo.cl", "12345", "Necesito acceso", "INGRESO"),
                "La contraseña debe tener mínimo 6 caracteres"
        );
    }

    @Test
    void crearRechazaUnCorreoConSolicitudPendiente() {
        when(solicitudRepository.findFirstByCorreoAndEstado("ana@ejemplo.cl", "PENDIENTE"))
                .thenReturn(Optional.of(solicitud));

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> solicitudService.crear(conDatos(
                        "Ana", "Pérez", "ana@ejemplo.cl", "clave123", "Necesito acceso", "INGRESO"
                ))
        );

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        assertEquals("Ya hay una solicitud pendiente con ese correo", error.getReason());
        verify(solicitudRepository, never()).save(any(SolicitudAcceso.class));
    }

    @Test
    void crearIngresoValidoConservaTodosLosDatosYHasheaLaContrasena() {
        SolicitudRequest datos = new SolicitudRequest(
                "Ana", "Pérez", "Chile", "Santiago", "ana@ejemplo.cl", "123456",
                "Necesito acceso", "INGRESO", 7, "area", "Urgencia"
        );
        when(solicitudRepository.findFirstByCorreoAndEstado("ana@ejemplo.cl", "PENDIENTE"))
                .thenReturn(Optional.empty());
        simularGuardado(10);

        SolicitudResponse respuesta = solicitudService.crear(datos);

        ArgumentCaptor<SolicitudAcceso> captor = ArgumentCaptor.forClass(SolicitudAcceso.class);
        verify(solicitudRepository).save(captor.capture());
        SolicitudAcceso guardada = captor.getValue();
        assertEquals(new SolicitudResponse(
                10, "Ana", "Pérez", "Chile", "Santiago", "ana@ejemplo.cl",
                "Necesito acceso", "PENDIENTE", "INGRESO", 7, "area", "Urgencia"
        ), respuesta);
        assertNotEquals("123456", guardada.getPasswordHash());
        assertTrue(cifrador.matches("123456", guardada.getPasswordHash()));
    }

    @Test
    void crearSinTipoUsaIngresoYValoresPorDefecto() {
        when(solicitudRepository.findFirstByCorreoAndEstado("ana@ejemplo.cl", "PENDIENTE"))
                .thenReturn(Optional.empty());
        simularGuardado(11);

        SolicitudResponse respuesta = solicitudService.crear(conDatos(
                "Ana", "Pérez", "ana@ejemplo.cl", "clave123", "Necesito acceso", null
        ));

        ArgumentCaptor<SolicitudAcceso> captor = ArgumentCaptor.forClass(SolicitudAcceso.class);
        verify(solicitudRepository).save(captor.capture());
        SolicitudAcceso guardada = captor.getValue();
        assertEquals(new SolicitudResponse(
                11, "Ana", "Pérez", "", "", "ana@ejemplo.cl",
                "Necesito acceso", "PENDIENTE", "INGRESO", null, "", ""
        ), respuesta);
        assertEquals("INGRESO", guardada.getTipo());
        assertEquals("", guardada.getPais());
        assertEquals("", guardada.getCiudad());
        assertEquals("", guardada.getCampo());
        assertEquals("", guardada.getValor());
        assertTrue(cifrador.matches("clave123", guardada.getPasswordHash()));
    }

    @Test
    void crearBajaSinContrasenaGuardaUnHashVacio() {
        when(solicitudRepository.findFirstByCorreoAndEstado("ana@ejemplo.cl", "PENDIENTE"))
                .thenReturn(Optional.empty());
        simularGuardado(12);

        SolicitudResponse respuesta = solicitudService.crear(conDatos(
                "Ana", "Pérez", "ana@ejemplo.cl", null, "Necesito baja", "BAJA"
        ));

        ArgumentCaptor<SolicitudAcceso> captor = ArgumentCaptor.forClass(SolicitudAcceso.class);
        verify(solicitudRepository).save(captor.capture());
        assertEquals("BAJA", respuesta.tipo());
        assertEquals("BAJA", captor.getValue().getTipo());
        assertTrue(captor.getValue().getPasswordHash() != null
                && !captor.getValue().getPasswordHash().isBlank());
    }

    @Test
    void crearCambioAceptaContrasenaCortaYLaHashea() {
        when(solicitudRepository.findFirstByCorreoAndEstado("ana@ejemplo.cl", "PENDIENTE"))
                .thenReturn(Optional.empty());
        simularGuardado(13);

        SolicitudResponse respuesta = solicitudService.crear(conDatos(
                "Ana", "Pérez", "ana@ejemplo.cl", "12345", "Necesito cambio", "CAMBIO"
        ));

        ArgumentCaptor<SolicitudAcceso> captor = ArgumentCaptor.forClass(SolicitudAcceso.class);
        verify(solicitudRepository).save(captor.capture());
        assertEquals("CAMBIO", respuesta.tipo());
        assertTrue(cifrador.matches("12345", captor.getValue().getPasswordHash()));
    }

    @Test
    void cambiarEstadoApruebaLaSolicitud() {
        prepararCambioDeEstado();

        assertEquals(respuestaEsperada("APROBADA"), solicitudService.cambiarEstado(1, "APROBADA"));
        assertEquals("APROBADA", solicitud.getEstado());
        verify(solicitudRepository).save(solicitud);
    }

    @Test
    void cambiarEstadoRechazaLaSolicitud() {
        prepararCambioDeEstado();

        assertEquals(respuestaEsperada("RECHAZADA"), solicitudService.cambiarEstado(1, "RECHAZADA"));
        assertEquals("RECHAZADA", solicitud.getEstado());
        verify(solicitudRepository).save(solicitud);
    }

    @Test
    void cambiarEstadoConservaPendiente() {
        prepararCambioDeEstado();

        assertEquals(respuestaEsperada("PENDIENTE"), solicitudService.cambiarEstado(1, "PENDIENTE"));
        assertEquals("PENDIENTE", solicitud.getEstado());
        verify(solicitudRepository).save(solicitud);
    }

    @Test
    void cambiarEstadoPermiteCreada() {
        prepararCambioDeEstado();

        assertEquals(respuestaEsperada("CREADA"), solicitudService.cambiarEstado(1, "CREADA"));
        assertEquals("CREADA", solicitud.getEstado());
        verify(solicitudRepository).save(solicitud);
    }

    @Test
    void cambiarEstadoRechazaUnEstadoNulo() {
        afirmarErrorDeEstado(null);
    }

    @Test
    void cambiarEstadoRechazaUnEstadoInexistente() {
        afirmarErrorDeEstado("OTRO");
    }

    @Test
    void cambiarEstadoFallaCuandoLaSolicitudNoExiste() {
        when(solicitudRepository.findById(99)).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> solicitudService.cambiarEstado(99, "APROBADA")
        );

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        assertEquals("Solicitud no encontrada", error.getReason());
        verify(solicitudRepository, never()).save(any(SolicitudAcceso.class));
    }

    @Test
    void eliminarBorraLaSolicitudEncontrada() {
        when(solicitudRepository.findById(1)).thenReturn(Optional.of(solicitud));

        solicitudService.eliminar(1);

        verify(solicitudRepository).delete(solicitud);
    }

    @Test
    void eliminarFallaCuandoLaSolicitudNoExiste() {
        when(solicitudRepository.findById(99)).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> solicitudService.eliminar(99)
        );

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        assertEquals("Solicitud no encontrada", error.getReason());
        verify(solicitudRepository, never()).delete(any(SolicitudAcceso.class));
    }

    @Test
    void seguridadHasheaUnaClaveNoNula() {
        String hash = Seguridad.hashear("clave123");

        assertNotEquals("clave123", hash);
        assertTrue(cifrador.matches("clave123", hash));
    }

    @Test
    void seguridadHasheaUnaClaveNulaComoVacia() {
        String hashNulo = Seguridad.hashear(null);
        String hashVacio = Seguridad.hashear("");

        assertTrue(hashNulo != null && !hashNulo.isBlank());
        assertTrue(hashVacio != null && !hashVacio.isBlank());
    }

    private SolicitudResponse respuestaEsperada() {
        return respuestaEsperada("PENDIENTE");
    }

    private SolicitudResponse respuestaEsperada(String estado) {
        return new SolicitudResponse(
                1, "Ana", "Pérez", "Chile", "Santiago", "ana@ejemplo.cl",
                "Necesito acceso", estado, "CAMBIO", 7, "area", "Urgencia"
        );
    }

    private SolicitudRequest conDatos(
            String nombre,
            String apellido,
            String correo,
            String contrasena,
            String justificacion,
            String tipo
    ) {
        return new SolicitudRequest(
                nombre, apellido, null, null, correo, contrasena,
                justificacion, tipo, null, null, null
        );
    }

    private void afirmarErrorDeCreacion(SolicitudRequest datos, String mensaje) {
        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> solicitudService.crear(datos)
        );

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        assertEquals(mensaje, error.getReason());
        verifyNoInteractions(solicitudRepository);
    }

    private void afirmarErrorDeEstado(String estado) {
        ResponseStatusException error = assertThrows(
                ResponseStatusException.class,
                () -> solicitudService.cambiarEstado(1, estado)
        );

        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        assertEquals("El estado indicado no existe", error.getReason());
        verifyNoInteractions(solicitudRepository);
    }

    private void simularGuardado(int id) {
        when(solicitudRepository.save(any(SolicitudAcceso.class))).thenAnswer(invocacion -> {
            SolicitudAcceso entidad = invocacion.getArgument(0);
            entidad.setId(id);
            return entidad;
        });
    }

    private void prepararCambioDeEstado() {
        when(solicitudRepository.findById(1)).thenReturn(Optional.of(solicitud));
        simularGuardado(1);
    }
}
