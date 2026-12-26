package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Request body for partially updating a customer profile (PATCH /api/profiles/{id}).
 *
 * <p>Omitted fields remain unchanged. An empty JSON object ({@code {}}) is a valid no-op.
 * Explicit {@code null} values for any field are tracked via {@code *Provided} flags and
 * rejected with {@code 400 Bad Request}. Sending {@code "tags": []} clears all tags.
 */
public class CustomerProfilePatchRequest {

	@Size(min = 2, max = 100, message = "name must be 2 to 100 characters")
	private String name;
	private boolean nameProvided;

	@Email(message = "email must be valid")
	@Size(min = 1, max = 254, message = "email must be nonblank and at most 254 characters")
	private String email;
	private boolean emailProvided;

	@Size(min = 5, max = 1000, message = "description must be 5 to 1000 characters")
	private String description;
	private boolean descriptionProvided;

	@Size(max = 10, message = "tags must contain at most 10 items")
	private List<
		@NotBlank(message = "tags must not contain blank values")
		@Size(min = 1, max = 40, message = "each tag must be 1 to 40 characters")
		String> tags;
	private boolean tagsProvided;

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name == null ? null : name.trim();
		this.nameProvided = true;
	}

	public boolean isNameProvided() {
		return nameProvided;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email == null ? null : email.trim();
		this.emailProvided = true;
	}

	public boolean isEmailProvided() {
		return emailProvided;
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
}
