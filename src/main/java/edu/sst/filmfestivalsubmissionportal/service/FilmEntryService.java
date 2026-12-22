package edu.sst.filmfestivalsubmissionportal.service;

import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryCreateRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryPatchRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryReplaceRequest;
import edu.sst.filmfestivalsubmissionportal.dto.FilmEntryResponse;
import edu.sst.filmfestivalsubmissionportal.entity.FilmEntry;
import edu.sst.filmfestivalsubmissionportal.entity.FilmmakerProfile;
import edu.sst.filmfestivalsubmissionportal.repository.FilmEntryRepository;
import edu.sst.filmfestivalsubmissionportal.repository.FilmmakerProfileRepository;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class FilmEntryService {

	private final FilmEntryRepository entryRepository;
	private final FilmmakerProfileRepository profileRepository;

	public FilmEntryService(FilmEntryRepository entryRepository, FilmmakerProfileRepository profileRepository) {
		this.entryRepository = entryRepository;
		this.profileRepository = profileRepository;
	}

	@Transactional
	public FilmEntryResponse create(FilmEntryCreateRequest request) {
		String title = requireNonBlank(request.title(), "Title must not be blank");
		FilmmakerProfile owner = loadOwnerOrThrow(request.ownerId());
		Set<String> tags = normalizeTags(request.tags());
		FilmEntry entry = new FilmEntry(title, normalizeOptionalText(request.synopsis()), tags, owner);
		return toResponse(entryRepository.saveAndFlush(entry));
	}

	@Transactional(readOnly = true)
	public List<FilmEntryResponse> findAll() {
		return entryRepository.findAll().stream().map(this::toResponse).toList();
	}

	@Transactional(readOnly = true)
	public FilmEntryResponse findById(Long id) {
		return toResponse(loadEntryOrThrow(id));
	}

	@Transactional
	public FilmEntryResponse replace(Long id, FilmEntryReplaceRequest request) {
		FilmEntry existing = loadEntryOrThrow(id);
		String title = requireNonBlank(request.title(), "Title must not be blank");
		FilmmakerProfile owner = loadOwnerOrThrow(request.ownerId());
		existing.setTitle(title);
		existing.setSynopsis(normalizeOptionalText(request.synopsis()));
		existing.setTags(normalizeTags(request.tags()));
		existing.setOwner(owner);
		return toResponse(entryRepository.saveAndFlush(existing));
	}

	@Transactional
	public FilmEntryResponse patch(Long id, FilmEntryPatchRequest request) {
		FilmEntry existing = loadEntryOrThrow(id);
		if (request.title() != null) {
			existing.setTitle(requireNonBlank(request.title(), "Title must not be blank"));
		}
		if (request.synopsis() != null) {
			existing.setSynopsis(normalizeOptionalText(request.synopsis()));
		}
		if (request.tags() != null) {
			existing.setTags(normalizeTags(request.tags()));
		}
		if (request.ownerId() != null) {
			existing.setOwner(loadOwnerOrThrow(request.ownerId()));
		}
		return toResponse(entryRepository.saveAndFlush(existing));
	}

	@Transactional(readOnly = true)
	public List<FilmEntryResponse> searchByTag(String tag) {
		String query = requireNonBlank(tag, "Tag query must not be blank");
		return entryRepository.findDistinctByTag(query).stream().map(this::toResponse).toList();
	}

	@Transactional(readOnly = true)
	public List<FilmEntryResponse> findByOwnerId(Long ownerId) {
		if (!profileRepository.existsById(ownerId)) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Filmmaker profile not found: " + ownerId);
		}
		return entryRepository.findByOwner_Id(ownerId).stream().map(this::toResponse).toList();
	}

	private FilmEntry loadEntryOrThrow(Long id) {
		return entryRepository.findById(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Film entry not found: " + id));
	}

	private FilmmakerProfile loadOwnerOrThrow(Long ownerId) {
		if (ownerId == null) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Owner ID is required");
		}
		return profileRepository.findById(ownerId)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Filmmaker profile not found: " + ownerId));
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

	private FilmEntryResponse toResponse(FilmEntry entity) {
		return new FilmEntryResponse(
				entity.getId(),
				entity.getTitle(),
				entity.getSynopsis(),
				List.copyOf(entity.getTags()),
				entity.getOwner().getId()
		);
	}

}
