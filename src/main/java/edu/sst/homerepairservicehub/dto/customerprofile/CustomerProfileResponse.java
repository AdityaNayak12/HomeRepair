package edu.sst.homerepairservicehub.dto.customerprofile;

import java.util.List;

/**
 * Response body representing a persisted customer profile.
 */
public record CustomerProfileResponse(
	Long id,
	String name,
	String email,
	String description,
	List<String> tags
) {
}
