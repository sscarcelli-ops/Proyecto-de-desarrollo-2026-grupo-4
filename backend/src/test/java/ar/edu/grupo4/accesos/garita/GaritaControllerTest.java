package ar.edu.grupo4.accesos.garita;

import ar.edu.grupo4.accesos.common.exception.GlobalExceptionHandler;
import ar.edu.grupo4.accesos.common.exception.NotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * US-37: el DNI de la búsqueda y de la foto de la garita tiene los mismos límites que el filtro por DNI de los
 * historiales, y la foto solo se entrega si el id del vínculo corresponde a ese DNI.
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

    @Test
    @DisplayName("US-37: la foto se pide con el DNI y el id del vínculo y se devuelve como imagen")
    void fotoConDniEIdDevuelveLaImagen() throws Exception {
        when(garitaService.descargarFoto("30111222", 10L))
            .thenReturn(new ByteArrayResource(new byte[] {1, 2, 3}));

        mockMvc.perform(get("/api/garita/foto").param("dni", "30111222").param("trabajadorId", "10"))
            .andExpect(status().isOk())
            .andExpect(content().contentType("image/jpeg"))
            .andExpect(content().bytes(new byte[] {1, 2, 3}));
    }

    @Test
    @DisplayName("US-37: la foto con un DNI inválido responde 400 y no se busca")
    void fotoConDniInvalidoDevuelve400() throws Exception {
        mockMvc.perform(get("/api/garita/foto").param("dni", "abc").param("trabajadorId", "10"))
            .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/garita/foto").param("trabajadorId", "10"))
            .andExpect(status().isBadRequest());

        verify(garitaService, never()).descargarFoto(anyString(), anyLong());
    }

    @Test
    @DisplayName("US-37: la foto sin el id del vínculo, o con un id que no es un número, responde 400 y no se busca")
    void fotoSinIdValidoDevuelve400() throws Exception {
        mockMvc.perform(get("/api/garita/foto").param("dni", "30111222"))
            .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/garita/foto").param("dni", "30111222").param("trabajadorId", "abc"))
            .andExpect(status().isBadRequest());

        verify(garitaService, never()).descargarFoto(anyString(), anyLong());
    }

    @Test
    @DisplayName("US-37: si el id no corresponde al DNI la foto responde 404")
    void fotoDeOtroDniDevuelve404() throws Exception {
        when(garitaService.descargarFoto("99999999", 10L)).thenThrow(new NotFoundException());

        mockMvc.perform(get("/api/garita/foto").param("dni", "99999999").param("trabajadorId", "10"))
            .andExpect(status().isNotFound());
    }
}
