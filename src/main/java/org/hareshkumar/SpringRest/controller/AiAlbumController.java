package org.hareshkumar.SpringRest.controller;

import java.util.Map;

import org.hareshkumar.SpringRest.model.Account;
import org.hareshkumar.SpringRest.service.AccountService;
import org.hareshkumar.SpringRest.service.AiAlbumService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/v1/ai/albums")
@Tag(name = "AI Album Controller", description = "RBAC-scoped RAG Q&A and Voice Search powered by Spring AI 2.0")
public class AiAlbumController {

    private final AiAlbumService aiAlbumService;
    private final AccountService accountService;

    public AiAlbumController(AiAlbumService aiAlbumService, AccountService accountService) {
        this.aiAlbumService = aiAlbumService;
        this.accountService = accountService;
    }

    public record AskRequest(String question) {}

    @PostMapping("/ask")
    @Operation(summary = "Ask a natural-language question about your photos (RBAC-scoped RAG)")
    @SecurityRequirement(name = "scribblerblogs-api")
    public ResponseEntity<?> ask(
            @RequestBody AskRequest request,
            Authentication authentication) {
        Account account = accountService.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
        boolean isAdmin = authentication.getAuthorities().toString().contains("ADMIN");

        String answer = aiAlbumService.askAboutMyPhotos(request.question(), account.getId(), isAdmin);
        return ResponseEntity.ok(Map.of("question", request.question(), "answer", answer));
    }

    @PostMapping(value = "/voice-search", consumes = "multipart/form-data")
    @Operation(summary = "Upload an audio clip to transcribe and search your photos via RAG")
    @SecurityRequirement(name = "scribblerblogs-api")
    public ResponseEntity<?> voiceSearch(
            @RequestPart("audio") MultipartFile audioFile,
            Authentication authentication) throws Exception {
        Account account = accountService.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
        boolean isAdmin = authentication.getAuthorities().toString().contains("ADMIN");

        return ResponseEntity.ok(aiAlbumService.voiceSearch(audioFile, account.getId(), isAdmin));
    }
}