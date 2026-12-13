package com.example.auth.dto;

import com.example.auth.model.User;
import com.example.auth.service.UserService;

// Lo que ve la persona en "Mi perfil". curso solo viene en cuentas de estudiante.
public record PerfilRespuesta(String email, String nombre, String role, String curso) {
    public static PerfilRespuesta desdeUsuario(User user) {
        return new PerfilRespuesta(user.getEmail(), user.getNombre(), user.getRole(),
                UserService.cursoEstudiante(user));
    }
}