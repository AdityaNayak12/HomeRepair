package edu.sst.homerepairservicehub.dto.repairrequest;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Request body for replacing all editable fields of a repair request (PUT /api/listings/{id}).
 */
public record RepairRequestReplaceRequest(
	@NotBlank(message = "title is required")
	@Size(max = 255, message = "title must be at most 255 characters")
	String title,

	@NotBlank(message = "description is required")
	@Size(max = 2000, message = "description must be at most 2000 characters")
	String description,

	@NotNull(message = "tags is required")
	List<@NotBlank(message = "tags must not contain blank values") String> tags,

	@NotNull(message = "ownerId is required")
	@Positive(message = "ownerId must be positive")
	Long ownerId
) {
}
