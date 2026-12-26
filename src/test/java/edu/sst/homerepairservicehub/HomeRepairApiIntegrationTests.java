package edu.sst.homerepairservicehub;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class HomeRepairApiIntegrationTests {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void customerProfileFullLifecycleAndSearch() throws Exception {
		// Create (201)
		MvcResult created = mockMvc.perform(post("/api/profiles")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
						"name": "Sam Patel",
						"email": "sam@example.test",
						"description": "Customer in North District",
						"tags": ["north-district", "NORTH-DISTRICT"]
					}
					"""))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.id").isNumber())
			.andExpect(jsonPath("$.name").value("Sam Patel"))
			.andExpect(jsonPath("$.email").value("sam@example.test"))
			.andExpect(jsonPath("$.description").value("Customer in North District"))
			.andExpect(jsonPath("$.tags", hasSize(1)))
			.andExpect(jsonPath("$.tags[0]").value("north-district"))
			.andReturn();

		long id = ((Number) JsonPath.read(created.getResponse().getContentAsString(), "$.id")).longValue();

		// Get by id (200) and list (200)
		mockMvc.perform(get("/api/profiles/{id}", id))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").value(id))
			.andExpect(jsonPath("$.name").value("Sam Patel"));

		mockMvc.perform(get("/api/profiles"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[?(@.id == " + id + ")].email").value("sam@example.test"));

		// Mixed-case tag search returns each record once
		mockMvc.perform(get("/api/profiles/search").param("tag", "North-District"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[?(@.id == " + id + ")]", hasSize(1)));

		// No results returns empty array
		mockMvc.perform(get("/api/profiles/search").param("tag", "nonexistent-zone"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$", hasSize(0)));

		// Duplicate email (case-insensitive) returns 409
		mockMvc.perform(post("/api/profiles")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
						"name": "Duplicate Sam",
						"email": "SAM@EXAMPLE.TEST",
						"description": "Another area",
						"tags": ["east-district"]
					}
					"""))
			.andExpect(status().isConflict());

		// PATCH rejects explicit null with 400
		mockMvc.perform(patch("/api/profiles/{id}", id)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
						"name": null,
						"description": "Updated North District"
					}
					"""))
			.andExpect(status().isBadRequest());

		// PATCH updates only supplied field; omitted fields remain unchanged
		mockMvc.perform(patch("/api/profiles/{id}", id)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
						"description": "Updated North District"
					}
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").value(id))
			.andExpect(jsonPath("$.name").value("Sam Patel"))
			.andExpect(jsonPath("$.email").value("sam@example.test"))
			.andExpect(jsonPath("$.description").value("Updated North District"))
			.andExpect(jsonPath("$.tags[0]").value("north-district"));

		// PUT replaces full editable state, preserves ID, allows same email in different case
		mockMvc.perform(put("/api/profiles/{id}", id)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
						"name": "Sam R. Patel",
						"email": "Sam@example.test",
						"description": "Moved to Central District",
						"tags": ["central-district", "urgent"]
					}
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").value(id))
			.andExpect(jsonPath("$.name").value("Sam R. Patel"))
			.andExpect(jsonPath("$.email").value("Sam@example.test"))
			.andExpect(jsonPath("$.description").value("Moved to Central District"))
			.andExpect(jsonPath("$.tags", containsInAnyOrder("central-district", "urgent")));

		// Missing profile (404) & invalid input (400)
		mockMvc.perform(get("/api/profiles/{id}", 999999L))
			.andExpect(status().isNotFound());

		mockMvc.perform(post("/api/profiles")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
						"name": " ",
						"email": "not-an-email",
						"description": "Valid desc",
						"tags": ["north-district"]
					}
					"""))
			.andExpect(status().isBadRequest());

		mockMvc.perform(patch("/api/profiles/{id}", id)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
						"description": "   "
					}
					"""))
			.andExpect(status().isBadRequest());

		mockMvc.perform(get("/api/profiles/search").param("tag", "   "))
			.andExpect(status().isBadRequest());

		mockMvc.perform(get("/api/profiles/search"))
			.andExpect(status().isBadRequest());
	}

	@Test
	void repairRequestFullLifecycleOwnerLookupAndErrors() throws Exception {
		long ownerId = createProfile("Sam Patel", "sam-listings@example.test", "North District", "north-district");
		long otherOwnerId = createProfile("Asha Rao", "asha@example.test", "South District", "south-district");

		// Unknown owner on create -> 404
		mockMvc.perform(post("/api/listings")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
						"title": "Orphan listing",
						"description": "Should fail",
						"tags": ["plumbing"],
						"ownerId": 999999
					}
					"""))
			.andExpect(status().isNotFound());

		// Existing owner with no listings -> 200 []
		mockMvc.perform(get("/api/listings/by-owner/{ownerId}", ownerId))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$", hasSize(0)));

		// Unknown owner lookup -> 404
		mockMvc.perform(get("/api/listings/by-owner/{ownerId}", 999999L))
			.andExpect(status().isNotFound());

		// Create listing (201)
		MvcResult created = mockMvc.perform(post("/api/listings")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
						"title": "Leaking kitchen tap",
						"description": "Kitchen tap leaks at the base",
						"tags": ["plumbing", "kitchen"],
						"ownerId": %d
					}
					""".formatted(ownerId)))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.id").isNumber())
			.andExpect(jsonPath("$.title").value("Leaking kitchen tap"))
			.andExpect(jsonPath("$.description").value("Kitchen tap leaks at the base"))
			.andExpect(jsonPath("$.tags", containsInAnyOrder("plumbing", "kitchen")))
			.andExpect(jsonPath("$.ownerId").value(ownerId))
			.andExpect(jsonPath("$.owner").doesNotExist())
			.andReturn();

		long listingId = ((Number) JsonPath.read(created.getResponse().getContentAsString(), "$.id")).longValue();

		// Get by id, list all, by owner
		mockMvc.perform(get("/api/listings/{id}", listingId))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.ownerId").value(ownerId))
			.andExpect(jsonPath("$.owner").doesNotExist());

		mockMvc.perform(get("/api/listings"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[?(@.id == " + listingId + ")].title").value("Leaking kitchen tap"));

		mockMvc.perform(get("/api/listings/by-owner/{ownerId}", ownerId))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$", hasSize(1)))
			.andExpect(jsonPath("$[0].id").value(listingId));

		// Mixed-case tag search & no results
		mockMvc.perform(get("/api/listings/search").param("tag", "PlUmBiNg"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[?(@.id == " + listingId + ")]", hasSize(1)));

		mockMvc.perform(get("/api/listings/search").param("tag", "roofing"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$", hasSize(0)));

		// PATCH rejects explicit null with 400
		mockMvc.perform(patch("/api/listings/{id}", listingId)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
						"title": "Leaking kitchen sink tap",
						"description": null
					}
					"""))
			.andExpect(status().isBadRequest());

		// PATCH updates only title; omitted fields remain unchanged
		mockMvc.perform(patch("/api/listings/{id}", listingId)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
						"title": "Leaking kitchen sink tap"
					}
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").value(listingId))
			.andExpect(jsonPath("$.title").value("Leaking kitchen sink tap"))
			.andExpect(jsonPath("$.description").value("Kitchen tap leaks at the base"))
			.andExpect(jsonPath("$.tags", containsInAnyOrder("plumbing", "kitchen")))
			.andExpect(jsonPath("$.ownerId").value(ownerId));

		// PUT replaces full editable state including owner reassignment
		mockMvc.perform(put("/api/listings/{id}", listingId)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
						"title": "Bathroom pipe leak",
						"description": "Pipe drips under sink",
						"tags": ["plumbing"],
						"ownerId": %d
					}
					""".formatted(otherOwnerId)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").value(listingId))
			.andExpect(jsonPath("$.title").value("Bathroom pipe leak"))
			.andExpect(jsonPath("$.description").value("Pipe drips under sink"))
			.andExpect(jsonPath("$.tags", hasSize(1)))
			.andExpect(jsonPath("$.ownerId").value(otherOwnerId));

		// Original owner now has empty list; new owner has 1
		mockMvc.perform(get("/api/listings/by-owner/{ownerId}", ownerId))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$", hasSize(0)));

		mockMvc.perform(get("/api/listings/by-owner/{ownerId}", otherOwnerId))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$", hasSize(1)))
			.andExpect(jsonPath("$[0].id").value(listingId));

		// Missing listing (404) & invalid input (400)
		mockMvc.perform(get("/api/listings/{id}", 999999L))
			.andExpect(status().isNotFound());

		mockMvc.perform(post("/api/listings")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
						"title": "",
						"description": "Missing title",
						"tags": ["plumbing"],
						"ownerId": %d
					}
					""".formatted(ownerId)))
			.andExpect(status().isBadRequest());

		mockMvc.perform(post("/api/listings")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
						"title": "Blank tag test",
						"description": "Has blank tag",
						"tags": ["   "],
						"ownerId": %d
					}
					""".formatted(ownerId)))
			.andExpect(status().isBadRequest());
	}

	@Test
	void emailConflictOnUpdateReturns409() throws Exception {
		createProfile("Owner One", "one@example.test", "Area 1", "area-1");
		long secondId = createProfile("Owner Two", "two@example.test", "Area 2", "area-2");

		mockMvc.perform(patch("/api/profiles/{id}", secondId)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
						"email": "ONE@EXAMPLE.TEST"
					}
					"""))
			.andExpect(status().isConflict());

		mockMvc.perform(put("/api/profiles/{id}", secondId)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
						"name": "Owner Two",
						"email": "one@example.test",
						"description": "Area 2",
						"tags": ["area-2"]
					}
					"""))
			.andExpect(status().isConflict());
	}

	private long createProfile(String name, String email, String description, String tag) throws Exception {
		MvcResult result = mockMvc.perform(post("/api/profiles")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
						"name": "%s",
						"email": "%s",
						"description": "%s",
						"tags": ["%s"]
					}
					""".formatted(name, email, description, tag)))
			.andExpect(status().isCreated())
			.andReturn();
		return ((Number) JsonPath.read(result.getResponse().getContentAsString(), "$.id")).longValue();
	}
}
