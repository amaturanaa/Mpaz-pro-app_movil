package com.example.auth.dto;

import com.example.auth.model.User;

public record PerfilRespuesta(String email, String nombre, String role) {
    public static PerfilRespuesta desdeUsuario(User user) {
        return new PerfilRespuesta(user.getEmail(), user.getNombre(), user.getRole());
    }
}
