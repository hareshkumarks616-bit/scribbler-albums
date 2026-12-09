package org.hareshkumar.SpringRest.mcp;

import java.util.List;

import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Service;
import org.hareshkumar.SpringRest.service.AiAlbumService;
import org.hareshkumar.SpringRest.service.AlbumService;
import org.springframework.context.annotation.Lazy;

@Service
public class AlbumMcpTools {

    private final AlbumService albumService;
    private final AiAlbumService aiAlbumService;

   public AlbumMcpTools(AlbumService albumService, @Lazy AiAlbumService aiAlbumService) {
    this.albumService = albumService;
    this.aiAlbumService = aiAlbumService;
}

    @Tool(description = "List all photo album names and descriptions for a given account ID")
    public List<String> listAlbumsByAccount(long accountId) {
        return albumService.findByAccount_id(accountId).stream()
                .map(a -> String.format("Album #%d: %s — %s", a.getId(), a.getName(), a.getDescription()))
                .toList();
    }

    @Tool(description = "Semantically search a user's photo albums using natural language via pgvector RAG")
    public String searchUserPhotos(long accountId, String query) {
        return aiAlbumService.askAboutMyPhotos(query, accountId, false);
    }

    @Bean
    public ToolCallbackProvider albumToolCallbackProvider(AlbumMcpTools tools) {
        return MethodToolCallbackProvider.builder()
                .toolObjects(tools)
                .build();
    }
}