package edu.sst.filmfestivalsubmissionportal.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import java.util.List;

public record FilmmakerProfileReplaceRequest(
		@NotBlank(message = "Name is required") String name,
		@NotBlank(message = "Email is required") @Email(message = "Email must be valid") String email,
		String bio,
		List<String> tags
) {
}
