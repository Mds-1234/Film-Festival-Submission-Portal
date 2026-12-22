package edu.sst.filmfestivalsubmissionportal.service;

import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileCreateRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfilePatchRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileReplaceRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmmakerProfileResponse;
import edu.sst.filmfestivalsubmissionportal.entity.FilmmakerProfile;
import edu.sst.filmfestivalsubmissionportal.repository.FilmmakerProfileRepository;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class FilmmakerProfileService {

	private final FilmmakerProfileRepository repository;

	public FilmmakerProfileService(FilmmakerProfileRepository repository) {
		this.repository = repository;
	}

	@Transactional
	public FilmmakerProfileResponse create(FilmmakerProfileCreateRequest request) {
		String name = requireNonBlank(request.name(), "Name must not be blank");
		String email = normalizeEmail(request.email());
		assertEmailAvailable(email, null);
		Set<String> tags = normalizeTags(request.tags());
		FilmmakerProfile entity = new FilmmakerProfile(name, email, normalizeOptionalText(request.bio()), tags);
		return toResponse(persist(entity));
	}

	@Transactional(readOnly = true)
	public List<FilmmakerProfileResponse> findAll() {
		return repository.findAll().stream().map(this::toResponse).toList();
	}

	@Transactional(readOnly = true)
	public FilmmakerProfileResponse findById(Long id) {
		return toResponse(loadOrThrow(id));
	}

	@Transactional
	public FilmmakerProfileResponse replace(Long id, FilmmakerProfileReplaceRequest request) {
		FilmmakerProfile existing = loadOrThrow(id);
		String name = requireNonBlank(request.name(), "Name must not be blank");
		String email = normalizeEmail(request.email());
		assertEmailAvailable(email, existing.getId());
		existing.setName(name);
		existing.setEmail(email);
		existing.setBio(normalizeOptionalText(request.bio()));
		existing.setTags(normalizeTags(request.tags()));
		return toResponse(persist(existing));
	}

	@Transactional
	public FilmmakerProfileResponse patch(Long id, FilmmakerProfilePatchRequest request) {
		FilmmakerProfile existing = loadOrThrow(id);
		if (request.name() != null) {
			existing.setName(requireNonBlank(request.name(), "Name must not be blank"));
		}
		if (request.email() != null) {
			String email = normalizeEmail(request.email());
			assertEmailAvailable(email, existing.getId());
			existing.setEmail(email);
		}
		if (request.bio() != null) {
			existing.setBio(normalizeOptionalText(request.bio()));
		}
		if (request.tags() != null) {
			existing.setTags(normalizeTags(request.tags()));
		}
		return toResponse(persist(existing));
	}

	@Transactional(readOnly = true)
	public List<FilmmakerProfileResponse> searchByTag(String tag) {
		String query = requireNonBlank(tag, "Tag query must not be blank");
		return repository.findDistinctByTag(query).stream().map(this::toResponse).toList();
	}

	private FilmmakerProfile loadOrThrow(Long id) {
		return repository.findById(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Filmmaker profile not found: " + id));
	}

	private void assertEmailAvailable(String email, Long currentId) {
		repository.findByEmailIgnoreCase(email).ifPresent(found -> {
			if (currentId == null || !found.getId().equals(currentId)) {
				throw new ResponseStatusException(HttpStatus.CONFLICT, "Contact email already in use: " + email);
			}
		});
	}

	private FilmmakerProfile persist(FilmmakerProfile entity) {
		try {
			return repository.saveAndFlush(entity);
		} catch (DataIntegrityViolationException ex) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Contact email already in use");
		}
	}

	private String normalizeEmail(String rawEmail) {
		return requireNonBlank(rawEmail, "Email must not be blank").toLowerCase(Locale.ROOT);
	}

	private String normalizeOptionalText(String value) {
		return value == null ? null : value.trim();
	}

	private String requireNonBlank(String value, String message) {
		if (value == null || value.isBlank()) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
		}
		return value.trim();
	}

	private Set<String> normalizeTags(List<String> rawTags) {
		Set<String> result = new LinkedHashSet<>();
		if (rawTags == null) {
			return result;
		}
		Set<String> seenLower = new HashSet<>();
		for (String rawTag : rawTags) {
			String cleaned = requireNonBlank(rawTag, "Tags must not contain blank values");
			String key = cleaned.toLowerCase(Locale.ROOT);
			if (seenLower.add(key)) {
				result.add(cleaned);
			}
		}
		return result;
	}

	private FilmmakerProfileResponse toResponse(FilmmakerProfile entity) {
		return new FilmmakerProfileResponse(
				entity.getId(),
				entity.getName(),
				entity.getEmail(),
				entity.getBio(),
				List.copyOf(entity.getTags())
		);
	}

}
