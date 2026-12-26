package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.CustomerProfileCreateRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfilePatchRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileReplaceRequest;
import edu.sst.homerepairservicehub.dto.CustomerProfileResponse;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.exception.InvalidRequestException;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Business logic and DTO mapping for customer profiles.
 */
@Service
@Transactional(readOnly = true)
public class CustomerProfileService {

	private final CustomerProfileRepository repository;

	public CustomerProfileService(CustomerProfileRepository repository) {
		this.repository = repository;
	}

	@Transactional
	public CustomerProfileResponse create(CustomerProfileCreateRequest request) {
		String name = requireNonBlank(request.name(), "name");
		String email = requireNonBlank(request.email(), "email");
		String description = requireNonBlank(request.description(), "description");
		List<String> tags = normalizeTags(request.tags());

		ensureEmailAvailable(email, null);

		CustomerProfile profile = new CustomerProfile(name, email, description, tags);
		return toResponse(saveHandlingConflict(profile, email));
	}

	public List<CustomerProfileResponse> findAll() {
		return repository.findAll().stream()
			.map(this::toResponse)
			.toList();
	}

	public CustomerProfileResponse findById(Long id) {
		return toResponse(getOrThrow(id));
	}

	@Transactional
	public CustomerProfileResponse replace(Long id, CustomerProfileReplaceRequest request) {
		CustomerProfile profile = getOrThrow(id);

		String name = requireNonBlank(request.name(), "name");
		String email = requireNonBlank(request.email(), "email");
		String description = requireNonBlank(request.description(), "description");
		List<String> tags = normalizeTags(request.tags());

		ensureEmailAvailable(email, id);

		profile.setName(name);
		profile.setEmail(email);
		profile.setDescription(description);
		profile.setTags(tags);

		return toResponse(saveHandlingConflict(profile, email));
	}

	@Transactional
	public CustomerProfileResponse patch(Long id, CustomerProfilePatchRequest request) {
		CustomerProfile profile = getOrThrow(id);

		if (request.isNameProvided()) {
			if (request.getName() == null) {
				throw new InvalidRequestException("name must not be null");
			}
			profile.setName(requireNonBlank(request.getName(), "name"));
		}
		if (request.isEmailProvided()) {
			if (request.getEmail() == null) {
				throw new InvalidRequestException("email must not be null");
			}
			String email = requireNonBlank(request.getEmail(), "email");
			ensureEmailAvailable(email, id);
			profile.setEmail(email);
		}
		if (request.isDescriptionProvided()) {
			if (request.getDescription() == null) {
				throw new InvalidRequestException("description must not be null");
			}
			profile.setDescription(requireNonBlank(request.getDescription(), "description"));
		}
		if (request.isTagsProvided()) {
			if (request.getTags() == null) {
				throw new InvalidRequestException("tags must not be null");
			}
			profile.setTags(normalizeTags(request.getTags()));
		}

		return toResponse(saveHandlingConflict(profile, profile.getEmail()));
	}

	public List<CustomerProfileResponse> searchByTag(String tag) {
		String trimmedTag = requireNonBlank(tag, "tag");
		return repository.findDistinctByTag(trimmedTag).stream()
			.map(this::toResponse)
			.toList();
	}

	private CustomerProfile getOrThrow(Long id) {
		return repository.findById(id)
			.orElseThrow(() -> new ResponseStatusException(
				HttpStatus.NOT_FOUND,
				"Customer profile not found: " + id
			));
	}

	private void ensureEmailAvailable(String email, Long excludeId) {
		repository.findByEmailIgnoreCase(email).ifPresent(existing -> {
			if (excludeId == null || !existing.getId().equals(excludeId)) {
				throw new ResponseStatusException(
					HttpStatus.CONFLICT,
					"Contact email is already in use: " + email
				);
			}
		});
	}

	private CustomerProfile saveHandlingConflict(CustomerProfile profile, String email) {
		try {
			return repository.saveAndFlush(profile);
		} catch (DataIntegrityViolationException ex) {
			throw new ResponseStatusException(
				HttpStatus.CONFLICT,
				"Contact email is already in use: " + email,
				ex
			);
		}
	}

	private String requireNonBlank(String value, String fieldName) {
		if (value == null || value.isBlank()) {
			throw new ResponseStatusException(
				HttpStatus.BAD_REQUEST,
				fieldName + " must not be blank"
			);
		}
		return value.trim();
	}

	private List<String> normalizeTags(Collection<String> rawTags) {
		Map<String, String> uniqueByLower = new LinkedHashMap<>();
		for (String raw : rawTags) {
			String trimmed = requireNonBlank(raw, "tag");
			uniqueByLower.putIfAbsent(trimmed.toLowerCase(Locale.ROOT), trimmed);
		}
		return List.copyOf(uniqueByLower.values());
	}

	private CustomerProfileResponse toResponse(CustomerProfile profile) {
		return new CustomerProfileResponse(
			profile.getId(),
			profile.getName(),
			profile.getEmail(),
			profile.getDescription(),
			List.copyOf(profile.getTags())
		);
	}
}
