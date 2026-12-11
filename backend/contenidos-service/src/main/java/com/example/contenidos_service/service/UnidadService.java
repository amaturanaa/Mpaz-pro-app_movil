package com.example.contenidos_service.service;

import java.util.List;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.example.contenidos_service.model.Estados;
import com.example.contenidos_service.model.Unidad;
import com.example.contenidos_service.repository.AsignaturaRepository;
import com.example.contenidos_service.repository.ObjetivoAprendizajeRepository;
import com.example.contenidos_service.repository.UnidadRepository;

@Service
public class UnidadService {

	private final UnidadRepository unidadRepository;
	private final AsignaturaRepository asignaturaRepository;
	private final ObjetivoAprendizajeRepository objetivoRepository;

	public UnidadService(UnidadRepository unidadRepository, AsignaturaRepository asignaturaRepository,
						 ObjetivoAprendizajeRepository objetivoRepository) {
		this.unidadRepository = unidadRepository;
		this.asignaturaRepository = asignaturaRepository;
		this.objetivoRepository = objetivoRepository;
	}

	/** Si viene asignaturaId filtra por esa asignatura; si no, devuelve todas. */
	public List<Unidad> listar(Long asignaturaId) {
		if (asignaturaId != null) {
			return unidadRepository.findByAsignaturaIdOrderByOrden(asignaturaId);
		}
		return unidadRepository.findAll();
	}

	public Optional<Unidad> buscar(Long id) {
		return unidadRepository.findById(id);
	}

	/**
	 * Crea una unidad. Siempre parte en "Borrador": el resto del flujo
	 * (En revisión, Autorizado, Publicado...) se recorre con PATCH /estado,
	 * que valida cada paso. Así no se puede crear una unidad ya publicada.
	 */
	public Unidad guardar(Unidad unidad) {
		validar(unidad);
		unidad.setId(null);
		unidad.setEstado(Estados.BORRADOR);
		return unidadRepository.save(unidad);
	}

	/**
	 * Edita los datos de una unidad (título, asignatura, orden...).
	 * - El estado NO se cambia por aquí: se conserva el que tenía
	 *   (para cambiarlo está PATCH /unidades/{id}/estado).
	 * - Una unidad Publicada no se puede editar (409): primero hay que
	 *   deshabilitarla y volverla a Borrador. Es la misma regla de la app.
	 */
	public Optional<Unidad> actualizar(Long id, Unidad datos) {
		Optional<Unidad> existente = unidadRepository.findById(id);
		if (existente.isEmpty()) {
			return Optional.empty();
		}
		String estadoActual = existente.get().getEstado();
		if (Estados.PUBLICADO.equals(estadoActual)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"Una unidad publicada no se puede editar. Primero deshabilítala y vuelve a Borrador.");
		}
		validar(datos);
		datos.setId(id);
		datos.setEstado(estadoActual);
		return Optional.of(unidadRepository.save(datos));
	}

	/** Cambia solo el estado, respetando el flujo permitido (ver Estados). */
	public Optional<Unidad> cambiarEstado(Long id, String nuevoEstado) {
		Optional<Unidad> existente = unidadRepository.findById(id);
		if (existente.isEmpty()) {
			return Optional.empty();
		}
		Unidad unidad = existente.get();
		Estados.validarTransicion(unidad.getEstado(), nuevoEstado);
		unidad.setEstado(nuevoEstado);
		return Optional.of(unidadRepository.save(unidad));
	}

	public boolean eliminar(Long id) {
		if (!unidadRepository.existsById(id)) {
			return false;
		}
		if (objetivoRepository.existsByUnidadId(id)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"No se puede eliminar: la unidad tiene objetivos de aprendizaje");
		}
		unidadRepository.deleteById(id);
		return true;
	}

	/** Reglas de los datos de una unidad (las mismas que revisa la app). 400 si no se cumplen. */
	private void validar(Unidad unidad) {
		String titulo = unidad.getTitulo() == null ? "" : unidad.getTitulo().trim();
		if (titulo.length() < 5 || titulo.length() > 60) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"El título es obligatorio y debe tener entre 5 y 60 caracteres");
		}
		unidad.setTitulo(titulo);
		if (unidad.getAsignaturaId() == null || !asignaturaRepository.existsById(unidad.getAsignaturaId())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La asignatura indicada no existe");
		}
	}
}