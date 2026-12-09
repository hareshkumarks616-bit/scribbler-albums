package org.hareshkumar.SpringRest.controller;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;

import org.apache.commons.lang3.RandomStringUtils;
import org.hareshkumar.SpringRest.model.Account;
import org.hareshkumar.SpringRest.model.Album;
import org.hareshkumar.SpringRest.model.Photo;
import org.hareshkumar.SpringRest.payload.auth.album.AlbumViewDTO;
import org.hareshkumar.SpringRest.payload.auth.album.AlbumpayloadDTO;
import org.hareshkumar.SpringRest.payload.auth.album.PhotoDTO;
import org.hareshkumar.SpringRest.payload.auth.album.PhotoPayloadDTO;
import org.hareshkumar.SpringRest.payload.auth.album.PhotoViewDTO;
import org.hareshkumar.SpringRest.service.AccountService;
import org.hareshkumar.SpringRest.service.AiAlbumService;
import org.hareshkumar.SpringRest.service.AlbumService;
import org.hareshkumar.SpringRest.service.PhotoService;
import org.hareshkumar.SpringRest.service.S3StorageService;
import org.hareshkumar.SpringRest.util.constants.AlbumError;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/api/v1/albums")
@Tag(name = "Album Controller", description = "Controller for album and photo management")
@Slf4j
public class AlbumController {

    static final int THUMBNAIL_WIDTH = 300;

    private final AccountService accountService;
    private final AlbumService albumService;
    private final PhotoService photoService;
    private final S3StorageService s3StorageService;
    private final AiAlbumService aiAlbumService;

    public AlbumController(
            AccountService accountService,
            AlbumService albumService,
            PhotoService photoService,
            S3StorageService s3StorageService,
            AiAlbumService aiAlbumService) {
        this.accountService = accountService;
        this.albumService = albumService;
        this.photoService = photoService;
        this.s3StorageService = s3StorageService;
        this.aiAlbumService = aiAlbumService;
    }

    @PostMapping(value = "/add", consumes = "application/json", produces = "application/json")
    @ResponseStatus(HttpStatus.CREATED)
    @ApiResponse(responseCode = "400", description = "Invalid payload")
    @ApiResponse(responseCode = "201", description = "Album added")
    @Operation(summary = "Add an Album")
    @SecurityRequirement(name = "scribblerblogs-api")
    public ResponseEntity<AlbumViewDTO> addAlbum(@Valid @RequestBody AlbumpayloadDTO albumpayloadDTO,
            Authentication authentication) {
        try {
            Album album = new Album();
            album.setName(albumpayloadDTO.getName());
            album.setDescription(albumpayloadDTO.getDescription());

            Account account = accountService.findByEmail(authentication.getName())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));

            album.setAccount(account);
            album = albumService.save(album);
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(new AlbumViewDTO(album.getId(), album.getName(), album.getDescription(), null));
        } catch (Exception e) {
            log.debug(AlbumError.ADD_ALBUM_ERROR.toString() + ": " + e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(null);
        }
    }

    @GetMapping(produces = "application/json")
    @ApiResponse(responseCode = "200", description = "List of albums")
    @ApiResponse(responseCode = "401", description = "Token missing")
    @ApiResponse(responseCode = "403", description = "Token Error")
    @Operation(summary = "List albums")
    @SecurityRequirement(name = "scribblerblogs-api")
    public List<AlbumViewDTO> albums(Authentication authentication) {
        Account account = accountService.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));

        boolean isAdmin = authentication.getAuthorities().toString().contains("ADMIN");
        List<Album> dbAlbums = isAdmin ? albumService.findAll() : albumService.findByAccount_id(account.getId());

        List<AlbumViewDTO> albums = new ArrayList<>();
        for (Album album : dbAlbums) {
            List<PhotoDTO> photos = new ArrayList<>();
            for (Photo photo : photoService.findByAlbumId(album.getId())) {
                String link = photo.getImageUrl() != null
                        ? photo.getImageUrl()
                        : "/api/v1/albums/" + album.getId() + "/photos/" + photo.getId();
                photos.add(new PhotoDTO(photo.getId(), photo.getName(), photo.getDescription(),
                        photo.getFileName(), link));
            }
            albums.add(new AlbumViewDTO(album.getId(), album.getName(), album.getDescription(), photos));
        }
        return albums;
    }

    @GetMapping(value = "/{album_id}", produces = "application/json")
    @ApiResponse(responseCode = "200", description = "Album retrieved")
    @ApiResponse(responseCode = "401", description = "Token missing")
    @ApiResponse(responseCode = "403", description = "Token Error")
    @Operation(summary = "Get album by ID")
    @SecurityRequirement(name = "scribblerblogs-api")
    public ResponseEntity<AlbumViewDTO> albums_by_id(@PathVariable long album_id, Authentication authentication) {
        Account account = accountService.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));

        Optional<Album> optionalAlbum = albumService.findById(album_id);
        if (optionalAlbum.isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(null);
        }

        Album album = optionalAlbum.get();
        boolean isAdmin = authentication.getAuthorities().toString().contains("ADMIN");
        if (account.getId() != album.getAccount().getId() && !isAdmin) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(null);
        }

        List<PhotoDTO> photos = new ArrayList<>();
        for (Photo photo : photoService.findByAlbumId(album.getId())) {
            String link = photo.getImageUrl() != null
                    ? photo.getImageUrl()
                    : "/api/v1/albums/" + album.getId() + "/photos/" + photo.getId();
            photos.add(new PhotoDTO(photo.getId(), photo.getName(), photo.getDescription(),
                    photo.getFileName(), link));
        }
        return ResponseEntity.ok(new AlbumViewDTO(album.getId(), album.getName(), album.getDescription(), photos));
    }

    @PostMapping(value = "/{album_id}/photos/{photo_id}/update", consumes = "application/json", produces = "application/json")
    @Operation(summary = "Update a Photo")
    @SecurityRequirement(name = "scribblerblogs-api")
    public ResponseEntity<PhotoViewDTO> update_photo(
            @PathVariable long album_id,
            @PathVariable long photo_id,
            @Valid @RequestBody PhotoPayloadDTO photoPayloadDTO,
            Authentication authentication) {
        try {
            Account account = accountService.findByEmail(authentication.getName())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));

            Optional<Album> optionalAlbum = albumService.findById(album_id);
            if (optionalAlbum.isEmpty()) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(null);
            }

            Album album = optionalAlbum.get();
            boolean isAdmin = authentication.getAuthorities().toString().contains("ADMIN");
            if (account.getId() != album.getAccount().getId() && !isAdmin) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(null);
            }

            Optional<Photo> optionalPhoto = photoService.findById(photo_id);
            if (optionalPhoto.isEmpty()) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(null);
            }

            Photo photo = optionalPhoto.get();
            if (photo.getAlbum().getId() != album_id) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(null);
            }

            photo.setName(photoPayloadDTO.getName());
            photo.setDescription(photoPayloadDTO.getDescription());
            photoService.save(photo);

            return ResponseEntity.ok(new PhotoViewDTO(photo.getId(), photo.getName(), photo.getDescription()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(null);
        }
    }

    @PostMapping(value = "/{album_id}/update", consumes = "application/json", produces = "application/json")
    @Operation(summary = "Update an Album")
    @SecurityRequirement(name = "scribblerblogs-api")
    public ResponseEntity<AlbumViewDTO> update_Album(
            @PathVariable long album_id,
            @Valid @RequestBody AlbumpayloadDTO albumpayloadDTO,
            Authentication authentication) {
        try {
            Account account = accountService.findByEmail(authentication.getName())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));

            Optional<Album> optionalAlbum = albumService.findById(album_id);
            if (optionalAlbum.isEmpty()) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(null);
            }

            Album album = optionalAlbum.get();
            boolean isAdmin = authentication.getAuthorities().toString().contains("ADMIN");
            if (account.getId() != album.getAccount().getId() && !isAdmin) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(null);
            }

            album.setName(albumpayloadDTO.getName());
            album.setDescription(albumpayloadDTO.getDescription());
            album = albumService.save(album);

            return ResponseEntity.ok(new AlbumViewDTO(album.getId(), album.getName(), album.getDescription(), null));
        } catch (Exception e) {
            log.debug(AlbumError.ADD_ALBUM_ERROR.toString() + ": " + e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(null);
        }
    }

    @DeleteMapping(value = "/{album_id}/photos/{photo_id}/delete")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Delete a photo")
    @SecurityRequirement(name = "scribblerblogs-api")
    public ResponseEntity<String> delete_photo(@PathVariable long album_id, @PathVariable long photo_id,
            Authentication authentication) {
        try {
            Account account = accountService.findByEmail(authentication.getName())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));

            Optional<Album> optionalAlbum = albumService.findById(album_id);
            if (optionalAlbum.isEmpty()) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Album not found.");
            }

            Album album = optionalAlbum.get();
            boolean isAdmin = authentication.getAuthorities().toString().contains("ADMIN");
            if (account.getId() != album.getAccount().getId() && !isAdmin) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body("You are not authorized to delete this photo.");
            }

            Optional<Photo> optionalPhoto = photoService.findById(photo_id);
            if (optionalPhoto.isEmpty()) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Photo not found.");
            }

            Photo photo = optionalPhoto.get();
            if (photo.getAlbum().getId() != album_id) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body("Photo does not belong to the specified album.");
            }

            s3StorageService.deleteObject(photo.getOriginalKey());
            s3StorageService.deleteObject(photo.getThumbnailKey());
            photoService.delete(photo);

            return ResponseEntity.status(HttpStatus.ACCEPTED).body("Photo deleted successfully.");
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("An error occurred while deleting the photo.");
        }
    }

    @DeleteMapping(value = "/{album_id}/delete")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Delete an Album")
    @SecurityRequirement(name = "scribblerblogs-api")
    public ResponseEntity<String> delete_album(@PathVariable long album_id, Authentication authentication) {
        try {
            Account account = accountService.findByEmail(authentication.getName())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));

            Optional<Album> optionalAlbum = albumService.findById(album_id);
            if (optionalAlbum.isEmpty()) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Album not found.");
            }

            Album album = optionalAlbum.get();
            boolean isAdmin = authentication.getAuthorities().toString().contains("ADMIN");
            if (account.getId() != album.getAccount().getId() && !isAdmin) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body("You are not authorized to delete this album.");
            }

            for (Photo photo : photoService.findByAlbumId(album.getId())) {
                s3StorageService.deleteObject(photo.getOriginalKey());
                s3StorageService.deleteObject(photo.getThumbnailKey());
                photoService.delete(photo);
            }

            albumService.delete(album);
            return ResponseEntity.status(HttpStatus.ACCEPTED)
                    .body("Album and all associated photos deleted successfully.");
        } catch (Exception e) {
            log.debug(AlbumError.ADD_ALBUM_ERROR.toString() + ": " + e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("An error occurred while deleting the album.");
        }
    }

    @PostMapping(value = "/{album_id}/upload-photos", consumes = { "multipart/form-data" })
    @Operation(summary = "Upload photo into album (S3/R2 + AI Vision + pgvector RAG)")
    @SecurityRequirement(name = "scribblerblogs-api")
    public ResponseEntity<List<HashMap<String, List<Object>>>> photos(
            @RequestPart(required = true) MultipartFile[] files,
            @PathVariable long album_id,
            Authentication authentication) {

        Account account = accountService.findByEmail(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));

        Optional<Album> optionalAlbum = albumService.findById(album_id);
        if (optionalAlbum.isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(null);
        }

        Album album = optionalAlbum.get();
        boolean isAdmin = authentication.getAuthorities().toString().contains("ADMIN");
        if (account.getId() != album.getAccount().getId() && !isAdmin) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(null);
        }

        List<Object> fileNamesWithSuccess = new ArrayList<>();
        List<Object> fileNamesWithError = new ArrayList<>();

        Arrays.asList(files).forEach(file -> {
            String contentType = file.getContentType();
            if (contentType != null && ("image/png".equals(contentType)
                    || "image/jpg".equals(contentType)
                    || "image/jpeg".equals(contentType))) {
                try {
                    String fileName = file.getOriginalFilename();
                    String generatedString = RandomStringUtils.secure().nextAlphanumeric(10);
                    String finalPhotoName = generatedString + "_" + fileName;

                    // 1. Upload original + 300px imgscalr thumbnail to Cloudflare R2 / AWS S3
                    S3StorageService.UploadResult upload = s3StorageService.uploadPhotoWithThumbnail(
                            file, album_id, finalPhotoName, THUMBNAIL_WIDTH);

                    // 2. Analyze image with Gemini 2.5 Flash Vision
                    String aiTags = aiAlbumService.analyzePhoto(file);

                    Photo photo = new Photo();
                    photo.setName(fileName);
                    photo.setFileName(finalPhotoName);
                    photo.setOriginalFileName(fileName);
                    photo.setImageUrl(upload.originalUrl());
                    photo.setThumbnailUrl(upload.thumbnailUrl());
                    photo.setOriginalKey(upload.originalKey());
                    photo.setThumbnailKey(upload.thumbnailKey());
                    photo.setAiTags(aiTags);
                    photo.setAlbum(album);
                    photo = photoService.save(photo);

                    // 3. Index into pgvector for RBAC-scoped RAG search
                    aiAlbumService.indexPhotoForRag(photo, account.getId());

                    fileNamesWithSuccess.add(new PhotoViewDTO(photo.getId(), photo.getName(), photo.getDescription()));
                } catch (Exception e) {
                    log.debug(AlbumError.PHOTO_UPLOAD_ERROR.toString() + ": " + e.getMessage());
                    fileNamesWithError.add(file.getOriginalFilename());
                }
            } else {
                fileNamesWithError.add(file.getOriginalFilename());
            }
        });

        HashMap<String, List<Object>> result = new HashMap<>();
        result.put("SUCCESS", fileNamesWithSuccess);
        result.put("ERRORS", fileNamesWithError);

        return ResponseEntity.ok(List.of(result));
    }
}