package in.tdb.meals.centre.contract;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateCentreRequest(
        @NotBlank(message = "Centre code is required")
                @Size(min = 2, max = 32, message = "Centre code must be 2 to 32 characters")
                @Pattern(
                        regexp = "^[A-Za-z0-9_-]+$",
                        message =
                                "Centre code may contain only letters, digits, hyphens, and"
                                        + " underscores")
                String code,
        @NotBlank(message = "Centre name is required")
                @Size(min = 2, max = 100, message = "Centre name must be 2 to 100 characters")
                String name) {}
