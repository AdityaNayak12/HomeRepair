package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Request body for partially updating a repair request (PATCH /api/listings/{id}).
 *
 * <p>Omitted fields remain unchanged. An empty JSON object ({@code {}}) is a valid no-op.
 * Explicit {@code null} values for any field are tracked via {@code *Provided} flags and
 * rejected with {@code 400 Bad Request}. Sending {@code "tags": []} clears all tags.
 */
public class RepairRequestPatchRequest {

	@Size(min = 2, max = 100, message = "title must be 2 to 100 characters")
	private String title;
	private boolean titleProvided;

	@Size(min = 5, max = 1000, message = "description must be 5 to 1000 characters")
	private String description;
	private boolean descriptionProvided;

	@Size(max = 10, message = "tags must contain at most 10 items")
	private List<
		@NotBlank(message = "tags must not contain blank values")
		@Size(min = 1, max = 40, message = "each tag must be 1 to 40 characters")
		String> tags;
	private boolean tagsProvided;

	@Positive(message = "ownerId must be positive")
	private Long ownerId;
	private boolean ownerIdProvided;

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title == null ? null : title.trim();
		this.titleProvided = true;
	}

	public boolean isTitleProvided() {
		return titleProvided;
	}

	public String getDescription() {
		return description;
	}

	public void setDescription(String description) {
		this.description = description == null ? null : description.trim();
		this.descriptionProvided = true;
	}

	public boolean isDescriptionProvided() {
		return descriptionProvided;
	}

	public List<String> getTags() {
		return tags;
	}

	public void setTags(List<String> tags) {
		if (tags != null) {
			this.tags = tags.stream()
				.map(tag -> tag == null ? null : tag.trim())
				.toList();
		} else {
			this.tags = null;
		}
		this.tagsProvided = true;
	}

	public boolean isTagsProvided() {
		return tagsProvided;
	}

	public Long getOwnerId() {
		return ownerId;
	}

	public void setOwnerId(Long ownerId) {
		this.ownerId = ownerId;
		this.ownerIdProvided = true;
	}

	public boolean isOwnerIdProvided() {
		return ownerIdProvided;
	}
}
