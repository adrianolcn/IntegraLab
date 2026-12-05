package com.integralab.theory;

import com.integralab.users.User;
import com.integralab.users.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import tools.jackson.databind.ObjectMapper;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TheoryProgressServiceTest {
    @Mock TheoryProgressRepository progressRepository;
    @Mock TheoryLessonRepository lessonRepository;
    @Mock UserRepository userRepository;
    TheoryProgressService service;
    User user;
    TheoryLesson lesson;
    TheoryProgress progress;

    @BeforeEach void setup() {
        service = new TheoryProgressService(progressRepository, lessonRepository, userRepository, new ObjectMapper());
        user = new User();
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        lesson = new TheoryLesson();
        ReflectionTestUtils.setField(lesson, "id", UUID.randomUUID());
        ReflectionTestUtils.setField(lesson, "miniQuiz", "[{\"options\":[\"A\",\"B\"],\"correctIndex\":1},{\"options\":[\"A\",\"B\"],\"correctIndex\":0}]");
        progress = new TheoryProgress(user, lesson);
    }
    private void existing() {
        when(userRepository.findByIdForUpdate(user.getId())).thenReturn(Optional.of(user));
        when(progressRepository.findByUserIdAndLessonId(user.getId(), lesson.getId())).thenReturn(Optional.of(progress));
        when(progressRepository.save(any())).thenAnswer(i -> i.getArgument(0));
    }
    @Test void gradesAnswersUsingStoredQuizAndKeepsBestResult() {
        existing();
        when(lessonRepository.findById(lesson.getId())).thenReturn(Optional.of(lesson));
        var correct = service.recordQuizResult(user.getId(), lesson.getId(), List.of(1, 0));
        assertEquals(2, correct.getQuizScore());
        assertTrue(correct.getQuizPassed());
        var retry = service.recordQuizResult(user.getId(), lesson.getId(), List.of(0, 1));
        assertEquals(2, retry.getQuizScore());
    }
    @Test void wrongAnswersDoNotPass() {
        existing();
        when(lessonRepository.findById(lesson.getId())).thenReturn(Optional.of(lesson));
        assertFalse(service.recordQuizResult(user.getId(), lesson.getId(), List.of(0, 1)).getQuizPassed());
    }
    @Test void rejectsIncompleteAndOutOfRangeAnswers() {
        when(lessonRepository.findById(lesson.getId())).thenReturn(Optional.of(lesson));
        for (var answers : List.of(List.of(1), List.of(3, 0), List.of(-1, 0))) {
            assertThrows(IllegalArgumentException.class, () -> service.recordQuizResult(user.getId(), lesson.getId(), answers));
        }
        verifyNoInteractions(userRepository, progressRepository);
    }
    @Test void rejectsMissingAnswers() {
        assertThrows(IllegalArgumentException.class, () -> service.recordQuizResult(user.getId(), lesson.getId(), null));
        assertThrows(IllegalArgumentException.class, () -> service.recordQuizResult(user.getId(), lesson.getId(), List.of()));
    }
    @Test void opensAndCompletesLesson() {
        existing();
        assertNotNull(service.markAsOpened(user.getId(), lesson.getId()).getOpenedAt());
        assertNotNull(service.markAsCompleted(user.getId(), lesson.getId()).getCompletedAt());
    }
    @Test void sandboxTimestampIsIdempotent() {
        existing();
        var first = service.markSandboxUsed(user.getId(), lesson.getId()).getSandboxUsedAt();
        assertEquals(first, service.markSandboxUsed(user.getId(), lesson.getId()).getSandboxUsedAt());
    }
}
