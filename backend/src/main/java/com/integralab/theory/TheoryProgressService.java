package com.integralab.theory;

import com.integralab.users.User;
import com.integralab.users.UserRepository;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.JsonNode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class TheoryProgressService {

    private final TheoryProgressRepository theoryProgressRepository;
    private final TheoryLessonRepository theoryLessonRepository;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    public TheoryProgressService(TheoryProgressRepository theoryProgressRepository, 
                                 TheoryLessonRepository theoryLessonRepository, 
                                 UserRepository userRepository, ObjectMapper objectMapper) {
        this.theoryProgressRepository = theoryProgressRepository;
        this.theoryLessonRepository = theoryLessonRepository;
        this.userRepository = userRepository;
        this.objectMapper = objectMapper;
    }

    public List<TheoryProgressDto> getUserProgress(UUID userId) {
        return theoryProgressRepository.findByUserId(userId)
                .stream()
                .map(TheoryProgressDto::new)
                .collect(Collectors.toList());
    }

    public TheoryProgressDto getLessonProgress(UUID userId, UUID lessonId) {
        return theoryProgressRepository.findByUserIdAndLessonId(userId, lessonId)
                .map(TheoryProgressDto::new)
                .orElse(null);
    }

    @Transactional
    public TheoryProgressDto markAsOpened(UUID userId, UUID lessonId) {
        TheoryProgress progress = getOrCreateProgress(userId, lessonId);
        if (progress.getOpenedAt() == null) {
            progress.setOpenedAt(LocalDateTime.now());
            progress = theoryProgressRepository.save(progress);
        }
        return new TheoryProgressDto(progress);
    }

    @Transactional
    public TheoryProgressDto markAsCompleted(UUID userId, UUID lessonId) {
        TheoryProgress progress = getOrCreateProgress(userId, lessonId);
        if (progress.getCompletedAt() == null) {
            progress.setCompletedAt(LocalDateTime.now());
            // Implicitly open if completing directly
            if (progress.getOpenedAt() == null) {
                progress.setOpenedAt(progress.getCompletedAt());
            }
            progress = theoryProgressRepository.save(progress);
        }
        return new TheoryProgressDto(progress);
    }

    @Transactional
    public TheoryProgressDto recordQuizResult(UUID userId, UUID lessonId, List<Integer> answers) {
        if (answers == null || answers.isEmpty() || answers.size() > 100) {
            throw new IllegalArgumentException("Submit an answer for every quiz question");
        }
        TheoryLesson lesson = theoryLessonRepository.findById(lessonId)
                .orElseThrow(() -> new IllegalArgumentException("Lesson not found"));
        JsonNode quiz;
        try {
            quiz = objectMapper.readTree(lesson.getMiniQuiz());
        } catch (Exception e) {
            throw new IllegalStateException("Lesson quiz is not configured", e);
        }
        if (quiz == null || !quiz.isArray() || quiz.isEmpty() || answers.size() != quiz.size()) {
            throw new IllegalArgumentException("Submit an answer for every quiz question");
        }
        int total = quiz.size();
        int score = 0;
        for (int i = 0; i < total; i++) {
            Integer answer = answers.get(i);
            if (answer == null || answer < 0 || answer >= quiz.get(i).path("options").size()) {
                throw new IllegalArgumentException("Quiz option is out of range");
            }
            if (answer == quiz.get(i).path("correctIndex").asInt()) score++;
        }
        
        TheoryProgress progress = getOrCreateProgress(userId, lessonId);
        progress.setQuizAttemptedAt(LocalDateTime.now());
        
        // Only update score if it's the first time or if the new score is strictly better
        if (progress.getQuizTotal() != total || score > progress.getQuizScore()) {
            progress.setQuizScore(score);
            progress.setQuizTotal(total);
            progress.setQuizPassed((double) score / total >= 0.7);
        }
        
        progress = theoryProgressRepository.save(progress);
        return new TheoryProgressDto(progress);
    }

    @Transactional
    public TheoryProgressDto markSandboxUsed(UUID userId, UUID lessonId) {
        TheoryProgress progress = getOrCreateProgress(userId, lessonId);
        if (progress.getSandboxUsedAt() == null) {
            progress.setSandboxUsedAt(LocalDateTime.now());
            progress = theoryProgressRepository.save(progress);
        }
        return new TheoryProgressDto(progress);
    }

    private TheoryProgress getOrCreateProgress(UUID userId, UUID lessonId) {
        // Serialize this user's writes even when the progress row does not exist yet.
        User user = userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        return theoryProgressRepository.findByUserIdAndLessonId(userId, lessonId)
                .orElseGet(() -> {
                    TheoryLesson lesson = theoryLessonRepository.findById(lessonId)
                            .orElseThrow(() -> new IllegalArgumentException("Lesson not found"));
                    return theoryProgressRepository.save(new TheoryProgress(user, lesson));
                });
    }
}
