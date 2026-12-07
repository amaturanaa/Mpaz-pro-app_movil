package com.example.auth.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import com.example.auth.model.User;
import com.example.auth.repository.UserRepository;
import com.example.auth.service.HashService;

/**
 * Crea al iniciar el servicio los usuarios de prueba (FICTICIOS) de cada perfil.
 * Si ya existen pero no tienen nombre, solo les completa el nombre. No cambia la contraseña.
 */
@Component
public class DatosIniciales implements CommandLineRunner {

    private final UserRepository userRepository;
    private final HashService hashService;

    public DatosIniciales(UserRepository userRepository, HashService hashService) {
        this.userRepository = userRepository;
        this.hashService = hashService;
    }

    @Override
    public void run(String... args) {
        crearSiNoExiste("utp@mpaz.cl", "UTP", "Jefatura UTP");
        crearSiNoExiste("docente@mpaz.cl", "DOCENTE", "Docente 2.º B");
        crearSiNoExiste("estudiante@mpaz.cl", "ESTUDIANTE", "Juan Pérez");
    }

    private void crearSiNoExiste(String email, String rol, String nombre) {
        User existente = userRepository.findByEmail(email);
        if (existente == null) {
            User user = new User();
            user.setEmail(email);
            user.setPassword(hashService.sha1("123456"));
            user.setRole(rol);
            user.setNombre(nombre);
            userRepository.save(user);
        } else if (existente.getNombre() == null || existente.getNombre().isBlank()) {
            existente.setNombre(nombre);
            userRepository.save(existente);
        }
    }
}