package org.hareshkumar.SpringRest.service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.content.Media;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Service;
import org.springframework.util.MimeTypeUtils;
import org.springframework.web.multipart.MultipartFile;
import org.hareshkumar.SpringRest.model.Photo;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class AiAlbumService {

    private final ChatClient chatClient;
    private final VectorStore vectorStore;

    public AiAlbumService(ChatClient.Builder chatClientBuilder, VectorStore vectorStore) {
        this.chatClient = chatClientBuilder.build();
        this.vectorStore = vectorStore;
    }

    /**
     * 1. MULTIMODAL VISION: Analyze uploaded image and generate searchable tags & description.
     */
    public String analyzePhoto(MultipartFile imageFile) {
        try {
            var mimeType = MimeTypeUtils.parseMimeType(
                    imageFile.getContentType() != null ? imageFile.getContentType() : "image/jpeg");
            var media = new Media(mimeType, new ByteArrayResource(imageFile.getBytes()));

            return chatClient.prompt()
                    .user(u -> u.text("Describe this photo in 2 concise sentences and list 5 comma-separated keywords.")
                            .media(media))
                    .call()
                    .content();
        } catch (Exception e) {
            log.warn("Vision analysis skipped: {}", e.getMessage());
            return "Image uploaded (AI analysis unavailable)";
        }
    }

    /**
     * 2. VECTOR INDEXING: Store photo metadata + AI caption in pgvector with accountId for RBAC isolation.
     */
    public void indexPhotoForRag(Photo photo, long accountId) {
        String content = String.format(
                "Photo ID: %d | Album: %s | Name: %s | Description: %s | AI Tags: %s | URL: %s",
                photo.getId(),
                photo.getAlbum().getName(),
                photo.getName(),
                photo.getDescription() != null ? photo.getDescription() : "",
                photo.getAiTags() != null ? photo.getAiTags() : "",
                photo.getImageUrl() != null ? photo.getImageUrl() : "");

        Document doc = new Document(
                "photo-" + photo.getId(),
                content,
                Map.of(
                        "accountId", String.valueOf(accountId),
                        "albumId", String.valueOf(photo.getAlbum().getId()),
                        "photoId", String.valueOf(photo.getId())));

        vectorStore.add(List.of(doc));
    }

    /**
     * 3. RBAC-SCOPED RAG: Answer natural-language questions strictly over the authenticated user's photos.
     */
    public String askAboutMyPhotos(String question, long accountId, boolean isAdmin) {
        var searchBuilder = SearchRequest.builder()
                .query(question)
                .topK(5);

        // Enforce strict tenant isolation: standard users ONLY search their own vectors
        if (!isAdmin) {
            var filter = new FilterExpressionBuilder().eq("accountId", String.valueOf(accountId)).build();
            searchBuilder.filterExpression(filter);
        }

        List<Document> relevantDocs = vectorStore.similaritySearch(searchBuilder.build());
        if (relevantDocs.isEmpty()) {
            return "No matching photos found in your albums.";
        }

        String context = relevantDocs.stream()
                .map(Document::getText)
                .collect(Collectors.joining("\n---\n"));

        return chatClient.prompt()
                .system("You are a secure photo-album assistant. Answer ONLY using the provided photo metadata context. "
                        + "Include photo names and URLs when relevant. Never invent photos.")
                .user("Context:\n" + context + "\n\nQuestion: " + question)
                .call()
                .content();
    }

    /**
     * 4. SPEECH-TO-RAG: Transcribe a voice note (mp3/wav/ogg) and immediately run RBAC-scoped RAG search.
     */
    public Map<String, String> voiceSearch(MultipartFile audioFile, long accountId, boolean isAdmin) throws Exception {
        var mimeType = MimeTypeUtils.parseMimeType(
                audioFile.getContentType() != null ? audioFile.getContentType() : "audio/mpeg");
        var audioMedia = new Media(mimeType, new ByteArrayResource(audioFile.getBytes()));

        String transcript = chatClient.prompt()
                .user(u -> u.text("Transcribe this audio clip verbatim. Return only the transcribed text.")
                        .media(audioMedia))
                .call()
                .content();

        String answer = askAboutMyPhotos(transcript, accountId, isAdmin);
        return Map.of("transcript", transcript, "answer", answer);
    }
}