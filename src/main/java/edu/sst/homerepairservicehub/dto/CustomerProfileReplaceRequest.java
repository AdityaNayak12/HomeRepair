package edu.sst.homerepairservicehub.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Request body for replacing all editable fields of a customer profile (PUT /api/profiles/{id}).
 */
public record CustomerProfileReplaceRequest(
	@NotBlank(message = "name is required")
	@Size(min = 2, max = 100, message = "name must be 2 to 100 characters")
	String name,

	@NotBlank(message = "email is required")
	@Email(message = "email must be valid")
	@Size(max = 254, message = "email must be at most 254 characters")
	String email,

	@NotBlank(message = "description is required")
	@Size(min = 5, max = 1000, message = "description must be 5 to 1000 characters")
	String description,

	@NotNull(message = "tags is required")
	@Size(max = 10, message = "tags must contain at most 10 items")
	List<
		@NotBlank(message = "tags must not contain blank values")
		@Size(min = 1, max = 40, message = "each tag must be 1 to 40 characters")
		String> tags
) {
    public CustomerProfileReplaceRequest{
        name = name == null ? null : name.trim();
        email = email == null ? null : email.trim();
        description = description == null ? null : description.trim();
        if(tags!=null){
            tags = tags.stream()
                .map(tag -> tag == null ? null : tag.trim())
                .toList();
        }
    }
}
