package edu.sst.homerepairservicehub.dto.repairrequest;

import java.util.List;

/**
 * Response body representing a persisted repair request listing.
 */
public record RepairRequestResponse(
	Long id,
	String title,
	String description,
	List<String> tags,
	Long ownerId
) {
}
