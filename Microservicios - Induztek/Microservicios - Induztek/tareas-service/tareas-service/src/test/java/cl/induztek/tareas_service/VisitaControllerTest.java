package cl.induztek.tareas_service;

import cl.induztek.tareas_service.controller.VisitaController;
import cl.induztek.tareas_service.dto.VisitaRequest;
import cl.induztek.tareas_service.dto.VisitaResponse;
import cl.induztek.tareas_service.service.VisitaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class VisitaControllerTest {

    @Mock
    private VisitaService visitaService;

    private MockMvc mockMvc;

    @BeforeEach
    void prepararController() {
        mockMvc = MockMvcBuilders.standaloneSetup(new VisitaController(visitaService)).build();
    }

    @Test
    void listarDevuelveLasVisitas() throws Exception {
        VisitaResponse respuesta = new VisitaResponse(
                1, "OT-2026-1301", 3, "2026-11-24", "SOLO_PRUEBAS", 2, null, ""
        );
        when(visitaService.listar(null, null)).thenReturn(List.of(respuesta));

        mockMvc.perform(get("/api/visitas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].numeroOt").value("OT-2026-1301"));

        verify(visitaService).listar(null, null);
    }

    @Test
    void crearDevuelveCreated() throws Exception {
        VisitaResponse respuesta = new VisitaResponse(
                1, "OT-2026-1301", 3, "2026-11-24", "SOLO_PRUEBAS", 2, null, ""
        );
        when(visitaService.crear(any(VisitaRequest.class))).thenReturn(respuesta);

        mockMvc.perform(post("/api/visitas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idInstalacion\":3,\"idIngenieroCargo\":2}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1));

        verify(visitaService).crear(any(VisitaRequest.class));
    }
}
