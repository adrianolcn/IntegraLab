package com.integralab.theory;

import jakarta.validation.constraints.*;
import java.util.List;

public class QuizRequest {
    @NotEmpty
    @Size(max = 100)
    private List<@NotNull @Min(0) Integer> answers;

    public List<Integer> getAnswers() { return answers; }
    public void setAnswers(List<Integer> answers) { this.answers = answers; }
}
