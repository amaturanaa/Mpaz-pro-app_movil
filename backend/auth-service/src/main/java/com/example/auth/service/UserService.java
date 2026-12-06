package com.example.auth.service;

import java.security.SecureRandom;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.example.auth.model.User;
import com.example.auth.repository.UserRepository;

@Service
public class UserService {

    // Letras y números fáciles de leer (sin 0/O ni 1/l) para la clave temporal.
    private static final String CARACTERES_CLAVE = "ABCDEFGHJKMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz23456789";
    private static final int LARGO_CLAVE_TEMPORAL = 8;
    private final SecureRandom aleatorio = new SecureRandom();

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private HashService hashService;

    // ---------- INICIAR SESIÓN (sin cambios) ----------
    public String login(String email, String password) {
        if (email == null || password == null) return null;

        User user = userRepository.findByEmail(email);

        if (user == null) return null;
        // compare SHA-1 hashes
        String hashedInput = hashService.sha1(password);
        if (!hashedInput.equals(user.getPassword())) return null;

        // el token incluye el rol del usuario
        return jwtService.generateToken(email, user.getRole());
    }

    public String getRole(String email) {
        User user = userRepository.findByEmail(email);
        return user == null ? null : user.getRole();
    }

    // ---------- REGISTRO ----------
    // El registro público siempre crea estudiantes.
    // Los roles UTP y DOCENTE se crean al iniciar el servicio (DatosIniciales).
    // 400 si faltan datos, 409 si el correo ya existe.
    public User register(String email, String password, String nombre) {
        String correo = limpiarCorreo(email);
        validarCorreo(correo);
        validarClave(password);
        validarNombre(nombre);

        if (userRepository.findByEmail(correo) != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe una cuenta con ese correo.");
        }

        User user = new User();
        user.setEmail(correo);
        user.setPassword(hashService.sha1(password));
        user.setRole("ESTUDIANTE");
        user.setNombre(nombre.trim());
        return userRepository.save(user);
    }

    // ---------- RECUPERAR CONTRASEÑA ----------
    // Los usuarios son ficticios y no hay correo real, así que el servidor
    // genera una clave temporal, la guarda cifrada y la devuelve.
    // 404 si la cuenta no existe.
    public String recuperar(String email) {
        String correo = limpiarCorreo(email);
        validarCorreo(correo);

        User user = userRepository.findByEmail(correo);
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No existe una cuenta con ese correo.");
        }

        String claveTemporal = generarClaveTemporal();
        user.setPassword(hashService.sha1(claveTemporal));
        userRepository.save(user);
        return claveTemporal;
    }

    // ---------- Reglas (las mismas que valida la app) ----------
    private String limpiarCorreo(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }

    private void validarCorreo(String correo) {
        if (!correo.matches("^[a-z0-9._%+-]+@[a-z0-9.-]+\\.[a-z]{2,}$")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El correo no es válido.");
        }
    }

    private void validarClave(String clave) {
        if (clave == null || clave.length() < 6 || clave.length() > 30 || clave.contains(" ")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La contraseña debe tener entre 6 y 30 caracteres, sin espacios.");
        }
    }

    private void validarNombre(String nombre) {
        if (nombre == null || nombre.trim().length() < 3 || nombre.trim().length() > 60) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "El nombre debe tener entre 3 y 60 caracteres.");
        }
    }

    private String generarClaveTemporal() {
        StringBuilder clave = new StringBuilder();
        for (int i = 0; i < LARGO_CLAVE_TEMPORAL; i++) {
            clave.append(CARACTERES_CLAVE.charAt(aleatorio.nextInt(CARACTERES_CLAVE.length())));
        }
        return clave.toString();
    }
}