package edu.sst.filmfestivalsubmissionportal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import edu.sst.filmfestivalsubmissionportal.repository.FilmEntryRepository;
import edu.sst.filmfestivalsubmissionportal.repository.FilmmakerProfileRepository;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
class FilmFestivalSubmissionPortalApplicationTests {

	private static final Pattern ID_PATTERN = Pattern.compile("\"id\"\\s*:\\s*(\\d+)");

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private FilmEntryRepository entryRepository;

	@Autowired
	private FilmmakerProfileRepository profileRepository;

	@BeforeEach
	void cleanDatabase() {
		entryRepository.deleteAll();
		profileRepository.deleteAll();
	}

	@Test
	void sampleWalkthroughAndCaseInsensitiveTagSearch() throws Exception {
		MvcResult profileResult = mockMvc.perform(post("/api/profiles")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Mira Sen",
								  "email": "mira@example.test",
								  "bio": "Independent documentary filmmaker",
								  "tags": ["documentary", "Documentary"]
								}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.name").value("Mira Sen"))
				.andExpect(jsonPath("$.email").value("mira@example.test"))
				.andExpect(jsonPath("$.bio").value("Independent documentary filmmaker"))
				.andExpect(jsonPath("$.tags.length()").value(1))
				.andExpect(jsonPath("$.tags[0]").value("documentary"))
				.andReturn();

		Long ownerId = extractId(profileResult.getResponse().getContentAsString());

		mockMvc.perform(post("/api/listings")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "title": "Night Market",
								  "synopsis": "Short documentary about an evening market",
								  "tags": ["short-film", "SHORT-FILM"],
								  "ownerId": %d
								}
								""".formatted(ownerId)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.title").value("Night Market"))
				.andExpect(jsonPath("$.synopsis").value("Short documentary about an evening market"))
				.andExpect(jsonPath("$.tags.length()").value(1))
				.andExpect(jsonPath("$.tags[0]").value("short-film"))
				.andExpect(jsonPath("$.ownerId").value(ownerId));

		mockMvc.perform(get("/api/profiles/search").param("tag", "DoCuMeNtArY"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].id").value(ownerId));

		mockMvc.perform(get("/api/listings/search").param("tag", "Short-Film"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].title").value("Night Market"));

		mockMvc.perform(get("/api/listings/by-owner/{ownerId}", ownerId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].title").value("Night Market"))
				.andExpect(jsonPath("$[0].ownerId").value(ownerId));
	}

	@Test
	void replaceAndPatchPreserveRulesAndExplicitNullBehavior() throws Exception {
		Long profileId = createProfile("Aarav Rao", "aarav@example.test", "Editor and director", "drama");
		Long secondProfileId = createProfile("Leena Das", "leena@example.test", "Producer", "indie");
		Long entryId = createListing("Monsoon Echoes", "Two strangers meet at a station", "feature", profileId);

		mockMvc.perform(put("/api/profiles/{id}", profileId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Aarav K. Rao",
								  "email": "aarav.rao@example.test",
								  "bio": null,
								  "tags": ["drama", "thriller"]
								}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(profileId))
				.andExpect(jsonPath("$.name").value("Aarav K. Rao"))
				.andExpect(jsonPath("$.email").value("aarav.rao@example.test"))
				.andExpect(jsonPath("$.bio").doesNotExist())
				.andExpect(jsonPath("$.tags.length()").value(2));

		mockMvc.perform(patch("/api/profiles/{id}", profileId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": null,
								  "bio": "Updated bio"
								}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(profileId))
				.andExpect(jsonPath("$.name").value("Aarav K. Rao"))
				.andExpect(jsonPath("$.email").value("aarav.rao@example.test"))
				.andExpect(jsonPath("$.bio").value("Updated bio"))
				.andExpect(jsonPath("$.tags.length()").value(2));

		mockMvc.perform(put("/api/listings/{id}", entryId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "title": "Monsoon Echoes Final Cut",
								  "synopsis": "Revised cut synopsis",
								  "tags": ["feature", "opening-night"],
								  "ownerId": %d
								}
								""".formatted(profileId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(entryId))
				.andExpect(jsonPath("$.title").value("Monsoon Echoes Final Cut"))
				.andExpect(jsonPath("$.synopsis").value("Revised cut synopsis"))
				.andExpect(jsonPath("$.tags.length()").value(2))
				.andExpect(jsonPath("$.ownerId").value(profileId));

		mockMvc.perform(patch("/api/listings/{id}", entryId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "title": null,
								  "ownerId": %d
								}
								""".formatted(secondProfileId)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(entryId))
				.andExpect(jsonPath("$.title").value("Monsoon Echoes Final Cut"))
				.andExpect(jsonPath("$.synopsis").value("Revised cut synopsis"))
				.andExpect(jsonPath("$.ownerId").value(secondProfileId));
	}

	@Test
	void validationConflictsMissingRecordsAndEmptyResults() throws Exception {
		mockMvc.perform(get("/api/profiles"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(0));

		mockMvc.perform(get("/api/listings"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(0));

		Long firstId = createProfile("Mira Sen", "mira@example.test", "Documentary", "documentary");
		createProfile("Dev Patel", "dev@example.test", "Animator", "animation");

		mockMvc.perform(post("/api/profiles")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Duplicate",
								  "email": "MIRA@EXAMPLE.TEST",
								  "bio": "Conflict check",
								  "tags": ["doc"]
								}
								"""))
				.andExpect(status().isConflict());

		mockMvc.perform(patch("/api/profiles/{id}", firstId)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "email": "dev@example.test"
								}
								"""))
				.andExpect(status().isConflict());

		mockMvc.perform(post("/api/profiles")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "   ",
								  "email": "not-an-email",
								  "tags": ["valid"]
								}
								"""))
				.andExpect(status().isBadRequest());

		mockMvc.perform(post("/api/profiles")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "Blank Tag",
								  "email": "blanktag@example.test",
								  "tags": ["   "]
								}
								"""))
				.andExpect(status().isBadRequest());

		mockMvc.perform(get("/api/profiles/search").param("tag", "   "))
				.andExpect(status().isBadRequest());

		mockMvc.perform(get("/api/profiles/search").param("tag", "unknown"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(0));

		mockMvc.perform(get("/api/listings/search").param("tag", "unknown"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(0));

		mockMvc.perform(get("/api/profiles/{id}", 999999))
				.andExpect(status().isNotFound());

		mockMvc.perform(get("/api/listings/{id}", 999999))
				.andExpect(status().isNotFound());

		mockMvc.perform(get("/api/listings/by-owner/{ownerId}", 999999))
				.andExpect(status().isNotFound());

		mockMvc.perform(get("/api/listings/by-owner/{ownerId}", firstId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(0));

		mockMvc.perform(post("/api/listings")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "title": "Orphan Film",
								  "synopsis": "No owner exists",
								  "tags": ["drama"],
								  "ownerId": 999999
								}
								"""))
				.andExpect(status().isNotFound());

		mockMvc.perform(post("/api/listings")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "title": "Missing Owner",
								  "synopsis": "Owner omitted",
								  "tags": ["drama"]
								}
								"""))
				.andExpect(status().isBadRequest());
	}

	private Long createProfile(String name, String email, String bio, String tag) throws Exception {
		MvcResult result = mockMvc.perform(post("/api/profiles")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "name": "%s",
								  "email": "%s",
								  "bio": "%s",
								  "tags": ["%s"]
								}
								""".formatted(name, email, bio, tag)))
				.andExpect(status().isCreated())
				.andReturn();
		return extractId(result.getResponse().getContentAsString());
	}

	private Long createListing(String title, String synopsis, String tag, Long ownerId) throws Exception {
		MvcResult result = mockMvc.perform(post("/api/listings")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{
								  "title": "%s",
								  "synopsis": "%s",
								  "tags": ["%s"],
								  "ownerId": %d
								}
								""".formatted(title, synopsis, tag, ownerId)))
				.andExpect(status().isCreated())
				.andReturn();
		return extractId(result.getResponse().getContentAsString());
	}

	private Long extractId(String json) {
		Matcher matcher = ID_PATTERN.matcher(json);
		if (!matcher.find()) {
			throw new IllegalStateException("No id found in response: " + json);
		}
		return Long.parseLong(matcher.group(1));
	}

}
