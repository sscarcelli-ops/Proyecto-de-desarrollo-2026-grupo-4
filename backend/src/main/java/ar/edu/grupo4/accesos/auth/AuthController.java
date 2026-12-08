package ar.edu.grupo4.accesos.auth;

import ar.edu.grupo4.accesos.auth.dto.CambiarPasswordRequest;
import ar.edu.grupo4.accesos.auth.dto.LoginRequest;
import ar.edu.grupo4.accesos.auth.dto.LoginResponse;
import ar.edu.grupo4.accesos.auth.dto.RegistroRequest;
import ar.edu.grupo4.accesos.auth.dto.UsuarioActualResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoints de sesión (/api/auth). Solo recibe el pedido y delega en AuthService. Login y registro son públicos;
 * el resto necesita token, y el id del usuario sale siempre del token, nunca del body.
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Sesión", description = "Inicio y cierre de sesión, registro, datos de la sesión y cambio de contraseña")
public class AuthController {

    private final AuthService authService;

    // Público (SecurityConfig). Los errores (credenciales inválidas, campos vacíos) los arma GlobalExceptionHandler
    @PostMapping("/login")
    @Operation(summary = "Iniciar sesión")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    // US-02: Público (SecurityConfig). Registro pasos 1 y 2: crea la cuenta e inicia sesión
    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registrarse (pasos 1 y 2: crea la cuenta e inicia sesión)")
    public LoginResponse registrar(@Valid @RequestBody RegistroRequest request) {
        return authService.registrar(request);
    }

    // Con token: quién es el usuario de la sesión. El frontend lo usa al recargar la página (useCurrentUser)
    @GetMapping("/me")
    @Operation(summary = "Obtener el usuario de la sesión")
    public UsuarioActualResponse me(@AuthenticationPrincipal Jwt jwt) {
        return authService.usuarioActual(Long.valueOf(jwt.getSubject()));
    }

    // US-05: cierra todas las sesiones del usuario. El token que se usó deja de valer aunque no haya vencido
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Cerrar todas las sesiones del usuario")
    public void logout(@AuthenticationPrincipal Jwt jwt) {
        authService.cerrarSesion(Long.valueOf(jwt.getSubject()));
    }

    // US-07: con token, para cualquier cuenta (también sin rol aprobado). Devuelve el token nuevo de esta sesión
    @PostMapping("/cambiar-contrasena")
    @Operation(summary = "Cambiar la contraseña")
    public LoginResponse cambiarPassword(@AuthenticationPrincipal Jwt jwt,
                                         @Valid @RequestBody CambiarPasswordRequest request) {
        return authService.cambiarPassword(Long.valueOf(jwt.getSubject()), request);
    }
}
