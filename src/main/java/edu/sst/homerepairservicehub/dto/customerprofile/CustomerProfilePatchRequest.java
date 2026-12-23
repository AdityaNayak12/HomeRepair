package edu.sst.homerepairservicehub.dto.customerprofile;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Request body for partially updating a customer profile (PATCH /api/profiles/{id}).
 *
 * <p>Omitted or explicit {@code null} fields are ignored and preserve the existing stored values.
 * Any non-null field that is blank or invalid returns {@code 400 Bad Request}.
 */
public record CustomerProfilePatchRequest(
	@Size(max = 255, message = "name must be at most 255 characters")
	String name,

	@Email(message = "email must be valid")
	@Size(max = 255, message = "email must be at most 255 characters")
	String email,

	@Size(max = 1000, message = "description must be at most 1000 characters")
	String description,

	List<@NotBlank(message = "tags must not contain blank values") String> tags
) {
}
