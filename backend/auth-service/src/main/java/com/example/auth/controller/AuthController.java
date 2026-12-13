package com.example.auth.controller;

import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import com.example.auth.dto.PerfilRespuesta;

import com.example.auth.service.UserService;

@RestController
@RequestMapping("/auth")
public class AuthController {

    @Autowired
    private UserService userService;

    // POST /auth/login  {email, password}
    //   correcto   -> 200 {status: "ok", token}
    //   incorrecto -> 401 {status: "error", token: "", message}
    @PostMapping("/login")
    public ResponseEntity<Map<String, String>> login(@RequestBody Map<String, String> request) {
        String email = request.get("email");
        String password = request.get("password");
        String token = userService.login(email, password);

        Map<String, String> resp = new HashMap<>();
        if (token == null) {
            resp.put("status", "error");
            resp.put("token", "");
            resp.put("message", "Correo o contraseña incorrectos.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(resp);
        }
        resp.put("status", "ok");
        resp.put("token", token);
        return ResponseEntity.ok(resp);
    }

    // POST /auth/register  {email, password, nombre, curso} -> 201 {message}
    // curso: "2° Básico A" o "2° Básico B"
    @PostMapping("/register")
    public ResponseEntity<Map<String, String>> register(@RequestBody Map<String, String> request) {
        userService.register(request.get("email"), request.get("password"),
                request.get("nombre"), request.get("curso"));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("message", "Usuario creado exitosamente!"));
    }

    // POST /auth/recuperar  {email} -> 200 {message, claveTemporal}
    @PostMapping("/recuperar")
    public Map<String, String> recuperar(@RequestBody Map<String, String> request) {
        String claveTemporal = userService.recuperar(request.get("email"));
        Map<String, String> resp = new HashMap<>();
        resp.put("message", "Se generó una contraseña temporal. Cámbiala en Mi perfil.");
        resp.put("claveTemporal", claveTemporal);
        return resp;
    }

    // GET /auth/perfil  (Authorization: Bearer <token>) -> 200 {email, nombre, role, curso}
    // Sin token válido -> 401 {message}
    @GetMapping("/perfil")
    public PerfilRespuesta perfil(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        return PerfilRespuesta.desdeUsuario(userService.perfil(authorization));
    }

    // PUT /auth/perfil  (Authorization: Bearer <token>)
    // body: {nombre, claveActual?, claveNueva?} -> 200 {email, nombre, role, curso}
    // Clave actual incorrecta -> 401; datos inválidos -> 400
    @PutMapping("/perfil")
    public PerfilRespuesta actualizarPerfil(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorization,
            @RequestBody Map<String, String> request) {
        return PerfilRespuesta.desdeUsuario(userService.actualizarPerfil(
                authorization,
                request.get("nombre"),
                request.get("claveActual"),
                request.get("claveNueva")));
    }

    // Convierte los errores del servicio (400, 401, 404, 409) en {message}
    // con el código HTTP correcto, para que Postman y la app lean el motivo.
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> manejarError(ResponseStatusException error) {
        String motivo = error.getReason() == null ? "Error" : error.getReason();
        return ResponseEntity.status(error.getStatusCode()).body(Map.of("message", motivo));
    }
}