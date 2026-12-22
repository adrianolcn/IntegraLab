package com.integralab.theory;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record QuizCheckRequest(@NotNull @Min(0) Integer answer) {}
