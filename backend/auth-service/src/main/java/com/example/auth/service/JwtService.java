package com.example.auth.service;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtService {

    private final SecretKey key;

    // La clave sale de application.properties (jwt.secret). El gateway usa
    // la misma clave en su application.yml para verificar la firma.
    public JwtService(@Value("${jwt.secret}") String secreto) {
        this.key = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
    }

    // El token lleva el rol del usuario (UTP, DOCENTE o ESTUDIANTE).
    // Si es estudiante, lleva también su código (ej: EST-004) y su curso
    // (ej: 2° Básico A): así cada estudiante tiene sus propios intentos y
    // notas, ve solo las pruebas de su curso, y en los informes del docente
    // aparece el código, nunca el nombre ni el correo.
    public String generateToken(String email, String role, String codigoEstudiante, String curso) {
        Date ahora = new Date();
        Date expiration = new Date(ahora.getTime() + 1000 * 60 * 60);
        var constructor = Jwts.builder()
                .subject(email)
                .claim("role", role);
        if (codigoEstudiante != null) {
            constructor = constructor.claim("codigo", codigoEstudiante);
        }
        if (curso != null) {
            constructor = constructor.claim("curso", curso);
        }
        return constructor
                .issuedAt(ahora)
                .expiration(expiration)
                .signWith(key)
                .compact();
    }

    // Correo (campo "sub") de un token válido; null si falta o no es válido.
    public String getEmailFromToken(String token) {
        if (token == null || token.isBlank()) return null;
        String jwt = token.startsWith("Bearer ") ? token.substring(7) : token;
        try {
            return Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(jwt)
                    .getPayload()
                    .getSubject();
        } catch (JwtException | IllegalArgumentException e) {
            return null;
        }
    }
}