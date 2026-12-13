package com.example.auth.service;

import java.security.SecureRandom;
import java.util.List;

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

    // Cursos del nivel. El estudiante elige el suyo al registrarse.
    public static final List<String> CURSOS = List.of("2° Básico A", "2° Básico B");
    // Curso de las cuentas de estudiante creadas antes de que existiera el campo.
    public static final String CURSO_POR_DEFECTO = "2° Básico B";

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private HashService hashService;

    // ---------- INICIAR SESIÓN ----------
    // Devuelve el token, o null si el correo o la contraseña no calzan.
    // El correo se limpia igual que en el registro: " Ana@MPAZ.cl" = "ana@mpaz.cl".
    public String login(String email, String password) {
        if (email == null || password == null) return null;

        String correo = limpiarCorreo(email);
        User user = userRepository.findByEmail(correo);

        if (user == null) return null;
        // Se compara el hash SHA-1 de lo que escribió con el guardado.
        String hashedInput = hashService.sha1(password);
        if (!hashedInput.equals(user.getPassword())) return null;

        // El token incluye el rol y, si es estudiante, su código y su curso.
        return jwtService.generateToken(correo, user.getRole(), codigoEstudiante(user), cursoEstudiante(user));
    }

    // Código del estudiante a partir de su id: id 4 -> "EST-004".
    // Es único (el id lo es) y no muestra datos personales.
    // Para docentes y UTP no hay código (null).
    public static String codigoEstudiante(User user) {
        if (!"ESTUDIANTE".equals(user.getRole()) || user.getId() == null) {
            return null;
        }
        return String.format("EST-%03d", user.getId());
    }

    // Curso del estudiante; si la cuenta es antigua y no tiene, el de por defecto.
    // Para docentes y UTP no hay curso (null).
    public static String cursoEstudiante(User user) {
        if (!"ESTUDIANTE".equals(user.getRole())) return null;
        String curso = user.getCurso();
        return (curso == null || curso.isBlank()) ? CURSO_POR_DEFECTO : curso;
    }

    public String getRole(String email) {
        User user = userRepository.findByEmail(email);
        return user == null ? null : user.getRole();
    }

    // ---------- REGISTRO ----------
    // El registro público siempre crea estudiantes.
    // Los roles UTP y DOCENTE se crean al iniciar el servicio (DatosIniciales).
    // 400 si faltan datos o el curso no existe, 409 si el correo ya existe.
    public User register(String email, String password, String nombre, String curso) {
        String correo = limpiarCorreo(email);
        validarCorreo(correo);
        validarClave(password);
        validarNombre(nombre);
        validarCurso(curso);

        if (userRepository.findByEmail(correo) != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya existe una cuenta con ese correo.");
        }

        User user = new User();
        user.setEmail(correo);
        user.setPassword(hashService.sha1(password));
        user.setRole("ESTUDIANTE");
        user.setNombre(nombre.trim());
        user.setCurso(curso);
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

    // ---------- MI PERFIL ----------
    // El correo sale del token (nunca del body), así cada persona
    // solo puede ver y cambiar su propia cuenta.
    // 401 si el token no es válido o la cuenta ya no existe.
    public User perfil(String authorization) {
        String email = jwtService.getEmailFromToken(authorization);
        if (email == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Tu sesión no es válida. Vuelve a iniciar sesión.");
        }
        User user = userRepository.findByEmail(email);
        if (user == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Tu sesión no es válida. Vuelve a iniciar sesión.");
        }
        return user;
    }

    // Cambia el nombre y, si viene claveNueva, también la contraseña.
    //  - nombre: obligatorio (el formulario siempre lo envía).
    //  - claveNueva vacía o ausente: la contraseña no se toca.
    //  - claveNueva con texto: exige claveActual correcta (401 si no).
    // 400 si el nombre o la clave nueva no cumplen las reglas.
    public User actualizarPerfil(String authorization, String nombre,
                                 String claveActual, String claveNueva) {
        User user = perfil(authorization);

        validarNombre(nombre);

        boolean cambiaClave = claveNueva != null && !claveNueva.isEmpty();
        if (cambiaClave) {
            if (claveActual == null || claveActual.isEmpty()
                    || !hashService.sha1(claveActual).equals(user.getPassword())) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                        "La contraseña actual no es correcta.");
            }
            validarClave(claveNueva);
            user.setPassword(hashService.sha1(claveNueva));
        }

        user.setNombre(nombre.trim());
        return userRepository.save(user);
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
        if (clave == null || clave.length() < 6 || clave.length() > 30
                || clave.chars().anyMatch(Character::isWhitespace)) {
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

    private void validarCurso(String curso) {
        if (curso == null || !CURSOS.contains(curso)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Elige tu curso: " + String.join(" o ", CURSOS) + ".");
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