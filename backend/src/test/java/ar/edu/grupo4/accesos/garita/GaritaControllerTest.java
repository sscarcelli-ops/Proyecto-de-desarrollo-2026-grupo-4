package ar.edu.grupo4.accesos.garita;

import ar.edu.grupo4.accesos.common.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * US-37: el DNI de la búsqueda de la garita tiene los mismos límites que el filtro por DNI de los historiales.
 */
class GaritaControllerTest {

    private final GaritaService garitaService = mock(GaritaService.class);
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new GaritaController(garitaService))
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();
    }

    @Test
    @DisplayName("US-37: un DNI de más de 10 caracteres responde 400 y no se busca")
    void buscarConDniLargoDevuelve400() throws Exception {
        mockMvc.perform(get("/api/garita/buscar").param("dni", "1".repeat(5000)))
            .andExpect(status().isBadRequest());

        verify(garitaService, never()).buscarPorDni(anyString());
    }

    @Test
    @DisplayName("US-37: un DNI con letras o símbolos responde 400 y no se busca")
    void buscarConDniNoNumericoDevuelve400() throws Exception {
        mockMvc.perform(get("/api/garita/buscar").param("dni", "30.111.222"))
            .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/garita/buscar").param("dni", "abc"))
            .andExpect(status().isBadRequest());

        verify(garitaService, never()).buscarPorDni(anyString());
    }

    @Test
    @DisplayName("US-37: un DNI válido se busca")
    void buscarConDniValidoBusca() throws Exception {
        mockMvc.perform(get("/api/garita/buscar").param("dni", "30111222"))
            .andExpect(status().isOk());

        verify(garitaService).buscarPorDni("30111222");
    }
}
