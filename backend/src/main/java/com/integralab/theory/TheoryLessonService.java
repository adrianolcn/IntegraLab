package com.integralab.theory;

import com.integralab.tracks.LearningModule;
import com.integralab.tracks.LearningModuleRepository;
import com.integralab.tracks.Mission;
import com.integralab.tracks.MissionRepository;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class TheoryLessonService {

    private final TheoryLessonRepository theoryLessonRepository;
    private final LearningModuleRepository learningModuleRepository;
    private final MissionRepository missionRepository;
    private final ObjectMapper objectMapper;

    public TheoryLessonService(TheoryLessonRepository theoryLessonRepository, 
                               LearningModuleRepository learningModuleRepository,
                               MissionRepository missionRepository,
                               ObjectMapper objectMapper) {
        this.theoryLessonRepository = theoryLessonRepository;
        this.learningModuleRepository = learningModuleRepository;
        this.missionRepository = missionRepository;
        this.objectMapper = objectMapper;
    }

    public List<TheoryLessonDto> getLessonsByModuleId(UUID moduleId, String language) {
        List<TheoryLesson> lessons = theoryLessonRepository.findByModuleIdOrderByOrderIndexAsc(moduleId);
        return lessons.stream()
                .map(lesson -> mapToDto(lesson, language))
                .collect(Collectors.toList());
    }

    public List<TheoryLessonDto> getLessonsByModuleSlug(String slug, String language) {
        Optional<LearningModule> moduleOpt = learningModuleRepository.findBySlug(slug);
        if (moduleOpt.isEmpty()) {
            throw new NoSuchElementException("Module not found with slug: " + slug);
        }
        return getLessonsByModuleId(moduleOpt.get().getId(), language);
    }

    public TheoryLessonDto getLessonById(UUID id, String language) {
        TheoryLesson lesson = theoryLessonRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Lesson not found with id: " + id));
        return mapToDto(lesson, language);
    }

    public QuizCheckResponse checkQuizAnswer(UUID lessonId, int questionIndex, int answer, String language) {
        TheoryLesson lesson = theoryLessonRepository.findById(lessonId)
                .orElseThrow(() -> new NoSuchElementException("Lesson not found with id: " + lessonId));
        lesson.setLocale(language);
        JsonNode question = readQuiz(lesson.getMiniQuiz()).path(questionIndex);
        if (question.isMissingNode()) {
            throw new NoSuchElementException("Quiz question not found");
        }
        if (answer < 0 || answer >= question.path("options").size()) {
            throw new IllegalArgumentException("Quiz option is out of range");
        }
        int correctIndex = question.path("correctIndex").asInt();
        return new QuizCheckResponse(answer == correctIndex, correctIndex, question.path("explanation").asText());
    }

    private String withoutAnswerKey(String miniQuiz) {
        if (miniQuiz == null || miniQuiz.isBlank()) {
            return miniQuiz;
        }
        List<Map<String, Object>> questions = new ArrayList<>();
        for (JsonNode question : readQuiz(miniQuiz)) {
            Map<String, Object> visible = new LinkedHashMap<>();
            visible.put("question", question.path("question"));
            visible.put("options", question.path("options"));
            questions.add(visible);
        }
        return objectMapper.writeValueAsString(questions);
    }

    private JsonNode readQuiz(String miniQuiz) {
        return objectMapper.readTree(miniQuiz == null || miniQuiz.isBlank() ? "[]" : miniQuiz);
    }

    private TheoryLessonDto mapToDto(TheoryLesson lesson, String language) {
        lesson.setLocale(language);
        TheoryLessonDto dto = new TheoryLessonDto(lesson);
        dto.setMiniQuiz(withoutAnswerKey(lesson.getMiniQuiz()));
        
        if (lesson.getRelatedMissionId() != null) {
            Optional<Mission> missionOpt = missionRepository.findById(lesson.getRelatedMissionId());
            missionOpt.ifPresent(mission -> {
                mission.setLocale(language);
                dto.setRelatedMissionSlug(mission.getSlug());
                dto.setRelatedMissionTitle(mission.getTitle());
            });
        }
        return dto;
    }
}
