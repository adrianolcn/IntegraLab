package com.integralab.missions;

import tools.jackson.databind.ObjectMapper;
import com.integralab.gamification.AttemptRequest;
import com.integralab.gamification.AttemptRepository;
import com.integralab.gamification.Progress;
import com.integralab.gamification.ProgressRepository;
import com.integralab.gamification.XpEventRepository;
import com.integralab.gamification.BadgeService;
import com.integralab.tracks.Mission;
import com.integralab.tracks.MissionOptionRepository;
import com.integralab.tracks.MissionRepository;
import com.integralab.tracks.ValidationStrategy;
import com.integralab.users.User;
import com.integralab.users.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.test.util.ReflectionTestUtils;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MissionAttemptServiceTest {

    private static final UUID USER_ID = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final UUID HTTP_TRACK_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID MISSION_ID = UUID.fromString("bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb");

    @Mock private AttemptRepository attemptRepository;
    @Mock private ProgressRepository progressRepository;
    @Mock private MissionRepository missionRepository;
    @Mock private UserRepository userRepository;
    @Mock private XpEventRepository xpEventRepository;
    @Mock private BadgeService badgeService;
    @Mock private MissionOptionRepository optionRepository;
    @Mock private jakarta.persistence.EntityManager entityManager;

    private MissionAttemptService service;
    private User user;
    private Mission mission;

    @BeforeEach
    void setUp() {
        service = new MissionAttemptService(
                attemptRepository,
                progressRepository,
                missionRepository,
                userRepository,
                xpEventRepository,
                badgeService,
                optionRepository,
                new MissionAnswerValidator(new ObjectMapper()), entityManager);

        user = new User("Student", "student@example.com", "encoded");
        ReflectionTestUtils.setField(user, "id", USER_ID);
        mission = new Mission();
        mission.setTitle("Create a product");
        mission.setExpectedAnswer("$.body.name=Demo product");
        mission.setIdealAnswer("""
                {"method":"POST","path":"/products","headers":{"Content-Type":"application/json"},"body":{"name":"Demo product"}}
                """);
        mission.setValidationStrategy(ValidationStrategy.JSON_PATH_EQUALS);
        mission.setXpReward(50);
        mission.setSuccessFeedback("Correct");
        mission.setErrorFeedback("Check the request body");

        when(missionRepository.findById(MISSION_ID)).thenReturn(Optional.of(mission));
        when(userRepository.findByIdForUpdate(USER_ID)).thenReturn(Optional.of(user));
    }

    @Test
    void correctStructuredRequestCompletesMissionAndAwardsXp() {
        when(progressRepository.findByUserIdAndMissionId(USER_ID, MISSION_ID)).thenReturn(Optional.empty());
        AttemptRequest request = request("""
                {"method":"POST","path":"/products","headers":{"Content-Type":"application/json"},"body":{"name":"Demo product"}}
                """);

        var result = service.submitAttempt(user, MISSION_ID, request, "pt-BR");

        assertTrue(result.isCorrect());
        assertTrue(result.isMissionCompleted());
        assertEquals(50, result.getXpEarned());
        assertEquals(50, user.getTotalXp());
        assertTrue(result.getIdealAnswer().contains("Demo product"));
        verify(xpEventRepository).save(any());
        verify(progressRepository).save(any(Progress.class));
        verify(attemptRepository).save(any());
    }

    @Test
    void completedMissionDoesNotAwardXpAgain() {
        Progress completedProgress = new Progress();
        completedProgress.setUser(user);
        completedProgress.setMission(mission);
        completedProgress.setCompleted(true);
        completedProgress.setAttemptsCount(1);
        when(progressRepository.findByUserIdAndMissionId(USER_ID, MISSION_ID)).thenReturn(Optional.of(completedProgress));
        AttemptRequest request = request("""
                {"method":"POST","path":"/products","headers":{},"body":{"name":"Demo product"}}
                """);

        var result = service.submitAttempt(user, MISSION_ID, request, "pt-BR");

        assertTrue(result.isCorrect());
        assertTrue(result.isAlreadyCompletedBefore());
        assertEquals(0, result.getXpEarned());
        verify(xpEventRepository, never()).save(any());
    }

    @Test
    void resubmissionAwardsTrackBadgeWhenNoMissionIsPending() {
        Progress completedProgress = new Progress();
        completedProgress.setUser(user);
        completedProgress.setMission(mission);
        completedProgress.setCompleted(true);
        when(progressRepository.findByUserIdAndMissionId(USER_ID, MISSION_ID)).thenReturn(Optional.of(completedProgress));
        when(progressRepository.countPendingMissions(USER_ID, HTTP_TRACK_ID)).thenReturn(0L);

        service.submitAttempt(user, MISSION_ID, request("{\"body\":{\"name\":\"Demo product\"}}"), "pt-BR");

        verify(badgeService).awardBadgeIfEligible(user, "TRACK_1_COMPLETED");
        verify(xpEventRepository, never()).save(any());
    }

    @Test
    void trackBadgeIsNotAwardedWhileMissionsArePending() {
        when(progressRepository.findByUserIdAndMissionId(USER_ID, MISSION_ID)).thenReturn(Optional.empty());
        when(progressRepository.countPendingMissions(USER_ID, HTTP_TRACK_ID)).thenReturn(1L);

        service.submitAttempt(user, MISSION_ID, request("{\"body\":{\"name\":\"Demo product\"}}"), "pt-BR");

        verify(badgeService).awardBadgeIfEligible(user, "FIRST_MISSION_COMPLETED");
        verify(badgeService, never()).awardBadgeIfEligible(user, "TRACK_1_COMPLETED");
    }

    private AttemptRequest request(String answer) {
        AttemptRequest request = new AttemptRequest();
        request.setAnswer(answer);
        return request;
    }
}
