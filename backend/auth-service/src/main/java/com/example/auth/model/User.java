package com.example.auth.model;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "users")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false)
    private String role;

    // nombre visible en "Mi perfil".
    // Puede quedar vacío en las cuentas antiguas; ddl-auto=update agrega la columna sola.
    @Column(length = 60)
    private String nombre;

    // Curso del estudiante (ej: "2° Básico A"). Solo lo tienen las cuentas
    // de estudiante; en UTP y docente queda vacío.
    @Column(length = 20)
    private String curso;
}