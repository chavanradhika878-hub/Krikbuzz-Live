package com.krikbuzz.backend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record PredictionRequest(
    @NotNull @Min(1) @Max(2) Integer innings,
    @NotNull @Min(0) @Max(19) Integer over,
    @NotNull @Pattern(regexp = "0-5|6-10|11+") String bucket
) {
}
