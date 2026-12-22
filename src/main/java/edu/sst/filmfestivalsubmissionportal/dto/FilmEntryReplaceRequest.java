package edu.sst.filmfestivalsubmissionportal.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record FilmEntryReplaceRequest(
		@NotBlank(message = "Title is required") String title,
		String synopsis,
		List<String> tags,
		@NotNull(message = "Owner ID is required") Long ownerId
) {
}
