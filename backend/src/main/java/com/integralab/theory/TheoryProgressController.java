package com.integralab.theory;

import com.integralab.users.UserRepository;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/theory-progress")
public class TheoryProgressController {

    private final TheoryProgressService theoryProgressService;
    private final UserRepository userRepository;

    public TheoryProgressController(TheoryProgressService theoryProgressService, UserRepository userRepository) {
        this.theoryProgressService = theoryProgressService;
        this.userRepository = userRepository;
    }

    @GetMapping("/me")
    public ResponseEntity<List<TheoryProgressDto>> getMyProgress(@AuthenticationPrincipal UserDetails userDetails) {
        UUID userId = getUserId(userDetails);
        return ResponseEntity.ok(theoryProgressService.getUserProgress(userId));
    }

    @GetMapping("/me/lessons/{lessonId}")
    public ResponseEntity<TheoryProgressDto> getLessonProgress(@AuthenticationPrincipal UserDetails userDetails,
                                                               @PathVariable UUID lessonId) {
        UUID userId = getUserId(userDetails);
        TheoryProgressDto progress = theoryProgressService.getLessonProgress(userId, lessonId);
        if (progress == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(progress);
    }

    @PostMapping("/lessons/{lessonId}/opened")
    public ResponseEntity<TheoryProgressDto> markAsOpened(@AuthenticationPrincipal UserDetails userDetails,
                                                          @PathVariable UUID lessonId) {
        UUID userId = getUserId(userDetails);
        return ResponseEntity.ok(theoryProgressService.markAsOpened(userId, lessonId));
    }

    @PostMapping("/lessons/{lessonId}/complete")
    public ResponseEntity<TheoryProgressDto> markAsCompleted(@AuthenticationPrincipal UserDetails userDetails,
                                                             @PathVariable UUID lessonId) {
        UUID userId = getUserId(userDetails);
        return ResponseEntity.ok(theoryProgressService.markAsCompleted(userId, lessonId));
    }

    @PostMapping("/lessons/{lessonId}/quiz")
    public ResponseEntity<TheoryProgressDto> recordQuizResult(@AuthenticationPrincipal UserDetails userDetails,
                                                              @PathVariable UUID lessonId,
                                                              @Valid @RequestBody QuizRequest request) {
        UUID userId = getUserId(userDetails);
        return ResponseEntity.ok(theoryProgressService.recordQuizResult(userId, lessonId, request.getAnswers()));
    }

    @PostMapping("/lessons/{lessonId}/sandbox-used")
    public ResponseEntity<TheoryProgressDto> markSandboxUsed(@AuthenticationPrincipal UserDetails userDetails,
                                                             @PathVariable UUID lessonId) {
        UUID userId = getUserId(userDetails);
        return ResponseEntity.ok(theoryProgressService.markSandboxUsed(userId, lessonId));
    }

    private UUID getUserId(UserDetails userDetails) {
        return userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new IllegalArgumentException("User not found"))
                .getId();
    }
}
