package edu.sst.homerepairservicehub.service;

import edu.sst.homerepairservicehub.dto.RepairRequestCreateRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestPatchRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestReplaceRequest;
import edu.sst.homerepairservicehub.dto.RepairRequestResponse;
import edu.sst.homerepairservicehub.entity.CustomerProfile;
import edu.sst.homerepairservicehub.entity.RepairRequest;
import edu.sst.homerepairservicehub.exception.InvalidRequestException;
import edu.sst.homerepairservicehub.repository.CustomerProfileRepository;
import edu.sst.homerepairservicehub.repository.RepairRequestRepository;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Business logic and DTO mapping for repair request listings.
 */
@Service
@Transactional(readOnly = true)
public class RepairRequestService {

	private final RepairRequestRepository repairRequestRepository;
	private final CustomerProfileRepository customerProfileRepository;

	public RepairRequestService(
		RepairRequestRepository repairRequestRepository,
		CustomerProfileRepository customerProfileRepository
	) {
		this.repairRequestRepository = repairRequestRepository;
		this.customerProfileRepository = customerProfileRepository;
	}

	@Transactional
	public RepairRequestResponse create(RepairRequestCreateRequest request) {
		String title = requireNonBlank(request.title(), "title");
		String description = requireNonBlank(request.description(), "description");
		List<String> tags = normalizeTags(request.tags());
		CustomerProfile owner = getOwnerOrThrow(request.ownerId());

		RepairRequest listing = new RepairRequest(title, description, tags, owner);
		return toResponse(repairRequestRepository.save(listing));
	}

	public List<RepairRequestResponse> findAll() {
		return repairRequestRepository.findAll().stream()
			.map(this::toResponse)
			.toList();
	}

	public RepairRequestResponse findById(Long id) {
		return toResponse(getOrThrow(id));
	}

	@Transactional
	public RepairRequestResponse replace(Long id, RepairRequestReplaceRequest request) {
		RepairRequest listing = getOrThrow(id);

		String title = requireNonBlank(request.title(), "title");
		String description = requireNonBlank(request.description(), "description");
		List<String> tags = normalizeTags(request.tags());
		CustomerProfile owner = getOwnerOrThrow(request.ownerId());

		listing.setTitle(title);
		listing.setDescription(description);
		listing.setTags(tags);
		listing.setOwner(owner);

		return toResponse(repairRequestRepository.save(listing));
	}

	@Transactional
	public RepairRequestResponse patch(Long id, RepairRequestPatchRequest request) {
		RepairRequest listing = getOrThrow(id);

		if (request.isTitleProvided()) {
			if (request.getTitle() == null) {
				throw new InvalidRequestException("title must not be null");
			}
			listing.setTitle(requireNonBlank(request.getTitle(), "title"));
		}
		if (request.isDescriptionProvided()) {
			if (request.getDescription() == null) {
				throw new InvalidRequestException("description must not be null");
			}
			listing.setDescription(requireNonBlank(request.getDescription(), "description"));
		}
		if (request.isTagsProvided()) {
			if (request.getTags() == null) {
				throw new InvalidRequestException("tags must not be null");
			}
			listing.setTags(normalizeTags(request.getTags()));
		}
		if (request.isOwnerIdProvided()) {
			if (request.getOwnerId() == null) {
				throw new InvalidRequestException("ownerId must not be null");
			}
			listing.setOwner(getOwnerOrThrow(request.getOwnerId()));
		}

		return toResponse(repairRequestRepository.save(listing));
	}

	public List<RepairRequestResponse> searchByTag(String tag) {
		String trimmedTag = requireNonBlank(tag, "tag");
		return repairRequestRepository.findDistinctByTag(trimmedTag).stream()
			.map(this::toResponse)
			.toList();
	}

	public List<RepairRequestResponse> findByOwnerId(Long ownerId) {
		if (!customerProfileRepository.existsById(ownerId)) {
			throw new ResponseStatusException(
				HttpStatus.NOT_FOUND,
				"Customer profile not found: " + ownerId
			);
		}
		return repairRequestRepository.findByOwner_Id(ownerId).stream()
			.map(this::toResponse)
			.toList();
	}

	private RepairRequest getOrThrow(Long id) {
		return repairRequestRepository.findById(id)
			.orElseThrow(() -> new ResponseStatusException(
				HttpStatus.NOT_FOUND,
				"Repair request not found: " + id
			));
	}

	private CustomerProfile getOwnerOrThrow(Long ownerId) {
		return customerProfileRepository.findById(ownerId)
			.orElseThrow(() -> new ResponseStatusException(
				HttpStatus.NOT_FOUND,
				"Customer profile not found: " + ownerId
			));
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

	private RepairRequestResponse toResponse(RepairRequest listing) {
		return new RepairRequestResponse(
			listing.getId(),
			listing.getTitle(),
			listing.getDescription(),
			List.copyOf(listing.getTags()),
			listing.getOwner().getId()
		);
	}
}
