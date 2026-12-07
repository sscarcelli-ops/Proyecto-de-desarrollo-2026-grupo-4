package ar.edu.grupo4.accesos.barrio;

import ar.edu.grupo4.accesos.barrio.dto.OperadorPasswordRequest;
import ar.edu.grupo4.accesos.common.exception.NotFoundException;
import ar.edu.grupo4.accesos.usuario.UsuarioService;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;

/** US-17: el Administrador define una contraseña nueva para un Operador. */
class OperadorPasswordServiceTest {

    private final OperadorRepository operadorRepository = mock(OperadorRepository.class);
    private final UsuarioService usuarioService = mock(UsuarioService.class);
    private OperadorService service;

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void abrirValidador() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void cerrarValidador() {
        factory.close();
    }

    @BeforeEach
    void setUp() {
        service = new OperadorService(operadorRepository, usuarioService);
    }

    @Test
    @DisplayName("US-17 CA-1 y CA-2: define la contraseña nueva y sube la versión de sesión (la anterior deja de servir)")
    void cambiaLaPassword() {
        when(operadorRepository.existsById(7L)).thenReturn(true);

        service.cambiarPassword(7L, new OperadorPasswordRequest("Nueva1234"));

        // restablecerPassword guarda el hash nuevo y sube la versión de sesión (US-06): tokens y contraseña vieja no valen
        verify(usuarioService).restablecerPassword(7L, "Nueva1234");
    }

    @Test
    @DisplayName("US-17: un id que no es de un Operador responde 404 y no toca ninguna cuenta")
    void idQueNoEsDeUnOperador() {
        when(operadorRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> service.cambiarPassword(99L, new OperadorPasswordRequest("Nueva1234")))
            .isInstanceOf(NotFoundException.class);
        verify(usuarioService, never()).restablecerPassword(anyLong(), anyString());
        verifyNoInteractions(usuarioService);
    }

    @Test
    @DisplayName("US-17 CA-3 (RNF-09): una contraseña válida pasa la validación del DTO")
    void passwordValidaPasaLaValidacion() {
        assertThat(validator.validate(new OperadorPasswordRequest("Nueva1234"))).isEmpty();
    }

    @ParameterizedTest(name = "[{index}] \"{0}\"")
    @NullAndEmptySource
    @ValueSource(strings = {"Ab1", "sinmayuscula1", "SINMINUSCULA1", "SinNumeroAlguno", "        "})
    @DisplayName("US-17 CA-3 (RNF-09): vacía, corta o sin mayúscula, minúscula o número se rechaza en el DTO")
    void passwordInvalidaSeRechaza(String password) {
        assertThat(validator.validate(new OperadorPasswordRequest(password))).isNotEmpty();
    }
}
