package com.integralab.sandbox;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/sandbox/http")
public class SandboxController {

    private final SandboxHttpService sandboxHttpService;

    public SandboxController(SandboxHttpService sandboxHttpService) {
        this.sandboxHttpService = sandboxHttpService;
    }

    @PostMapping("/request")
    public ResponseEntity<SandboxHttpResponse> executeRequest(@RequestBody SandboxHttpRequest request,
            @RequestHeader(value = "Accept-Language", defaultValue = "pt-BR") String language) {
        SandboxHttpResponse response = sandboxHttpService.processRequest(request, language);
        return ResponseEntity.ok(response);
    }
}
