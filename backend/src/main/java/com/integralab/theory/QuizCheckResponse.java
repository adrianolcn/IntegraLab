package com.integralab.theory;

public record QuizCheckResponse(boolean correct, int correctIndex, String explanation) {}
