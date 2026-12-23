package edu.sst.homerepairservicehub.dto.customerprofile;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Request body for creating a customer profile (POST /api/profiles).
 */
public record CustomerProfileCreateRequest(
	@NotBlank(message = "name is required")
	@Size(max = 255, message = "name must be at most 255 characters")
	String name,

	@NotBlank(message = "email is required")
	@Email(message = "email must be valid")
	@Size(max = 255, message = "email must be at most 255 characters")
	String email,

	@NotBlank(message = "description is required")
	@Size(max = 1000, message = "description must be at most 1000 characters")
	String description,

	@NotNull(message = "tags is required")
	List<@NotBlank(message = "tags must not contain blank values") String> tags
) {
}
