package edu.sst.homerepairservicehub.dto.repairrequest;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * Request body for partially updating a repair request (PATCH /api/listings/{id}).
 *
 * <p>Omitted or explicit {@code null} fields are ignored and preserve the existing stored values.
 * Any non-null field that is blank or invalid returns {@code 400 Bad Request}.
 */
public record RepairRequestPatchRequest(
	@Size(max = 255, message = "title must be at most 255 characters")
	String title,

	@Size(max = 2000, message = "description must be at most 2000 characters")
	String description,

	List<@NotBlank(message = "tags must not contain blank values") String> tags,

	@Positive(message = "ownerId must be positive")
	Long ownerId
) {
}
