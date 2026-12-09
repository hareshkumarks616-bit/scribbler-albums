package org.hareshkumar.SpringRest.controller;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;

import org.hareshkumar.SpringRest.model.Account;
import org.hareshkumar.SpringRest.model.Album;
import org.hareshkumar.SpringRest.model.Photo;
import org.hareshkumar.SpringRest.payload.auth.AccountDTO;
import org.hareshkumar.SpringRest.payload.auth.AccountViewDTO;
import org.hareshkumar.SpringRest.payload.auth.AuthoritiesDTO;
import org.hareshkumar.SpringRest.payload.auth.PasswordDTO;
import org.hareshkumar.SpringRest.payload.auth.ProfileDTO;
import org.hareshkumar.SpringRest.payload.auth.TokenDTO;
import org.hareshkumar.SpringRest.payload.auth.UserLoginDTO;
import org.hareshkumar.SpringRest.service.AccountService;
import org.hareshkumar.SpringRest.service.AlbumService;
import org.hareshkumar.SpringRest.service.PhotoService;
import org.hareshkumar.SpringRest.service.TokenService;
import org.hareshkumar.SpringRest.util.constants.AccountError;
import org.hareshkumar.SpringRest.util.constants.AccountSuccess;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.util.FileSystemUtils;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/api/v1/auth")
@CrossOrigin(origins = "http://localhost:3000", maxAge = 3600)
@Tag(name = "Auth Controller", description = "Controller for Account management")
@Slf4j
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final TokenService tokenService;
    private final AccountService accountService;
    private final PasswordEncoder passwordEncoder;
    
    // ✅ Injected Album and Photo services for cascading deletes
    private final AlbumService albumService;
    private final PhotoService photoService;

    public AuthController(AuthenticationManager authenticationManager, TokenService tokenService,
            AccountService accountService, PasswordEncoder passwordEncoder, 
            AlbumService albumService, PhotoService photoService) {
        this.authenticationManager = authenticationManager;
        this.tokenService = tokenService;
        this.accountService = accountService;
        this.passwordEncoder = passwordEncoder;
        this.albumService = albumService;
        this.photoService = photoService;
    }

    @PostMapping("/token")
    @ResponseStatus(HttpStatus.OK)
    public ResponseEntity<TokenDTO> token(@Valid @RequestBody UserLoginDTO userLogin) throws AuthenticationException {
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            userLogin.getEmail(),
                            userLogin.getPassword()));
            return ResponseEntity.ok(new TokenDTO(tokenService.generateToken(authentication)));
        } catch (Exception e) {
            log.debug(AccountError.TOKEN_GENERATION_ERROR.toString() + ": " + e.getMessage());
            return new ResponseEntity<>(new TokenDTO(null), HttpStatus.BAD_REQUEST);
        }
    }

    @PostMapping(value = "/users/add", consumes = "application/json", produces = "application/json")
    @ResponseStatus(HttpStatus.CREATED)
    @ApiResponse(responseCode = "400", description = "Please enter a valid email and Password length between 6 to 20 Chat")
    @ApiResponse(responseCode = "200", description = "Account added")
    @Operation(summary = "Add a new User")
    public ResponseEntity<HashMap<String, String>> addUser(@Valid @RequestBody AccountDTO accountDTO) {
        try {
            Account account = new Account();
            account.setEmail(accountDTO.getEmail());
            account.setPassword(passwordEncoder.encode(accountDTO.getPassword()));
            account.setAuthorities("ROLE_USER");
            accountService.save(account);

            HashMap<String, String> response = new HashMap<>();
            response.put("message", AccountSuccess.ACCOUNT_ADDED.toString());
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            log.debug(AccountError.ADD_ACCOUNT_ERROR.toString() + ": " + e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(null);
        }
    }

    @GetMapping(value = "/users", produces = "application/json")
    @ApiResponse(responseCode = "200", description = "List of users")
    @ApiResponse(responseCode = "401", description = "Token missing")
    @ApiResponse(responseCode = "403", description = "Token Error")
    @Operation(summary = "List user api")
    @SecurityRequirement(name = "scribblerblogs-api")
    public List<AccountViewDTO> Users() {
        List<AccountViewDTO> accounts = new ArrayList<>();

        for (Account account : accountService.findall()) {
            accounts.add(new AccountViewDTO(account.getId(), account.getEmail(), account.getAuthorities()));
        }
        return accounts;
    }

    @PostMapping(value = "/users/{user_id}/update-authorities", produces = "application/json", consumes = "application/json")
    @ApiResponse(responseCode = "200", description = "Update Authorities")
    @ApiResponse(responseCode = "401", description = "Token missing")
    @ApiResponse(responseCode = "400", description = "Invalid user ID")
    @ApiResponse(responseCode = "403", description = "Token Error")
    @Operation(summary = "Update Authorities")
    @SecurityRequirement(name = "scribblerblogs-api")
    public ResponseEntity<AccountViewDTO> update_auth(@Valid @RequestBody AuthoritiesDTO authoritiesDTO,
            @PathVariable long user_id) {
        Optional<Account> optionalAccount = accountService.findByID(user_id);
        if (optionalAccount.isPresent()) {
            Account account = optionalAccount.get();
            account.setAuthorities(authoritiesDTO.getAuthorities());
            accountService.save(account);
            AccountViewDTO accountViewDTO = new AccountViewDTO(account.getId(), account.getEmail(),
                    account.getAuthorities());
            return ResponseEntity.ok(accountViewDTO);
        }
        return new ResponseEntity<AccountViewDTO>(new AccountViewDTO(), HttpStatus.BAD_REQUEST);
    }

    @GetMapping(value = "/profile", produces = "application/json")
    @ApiResponse(responseCode = "200", description = "View Profile")
    @ApiResponse(responseCode = "401", description = "Token missing")
    @ApiResponse(responseCode = "403", description = "Token Error")
    @Operation(summary = "View profile")
    @SecurityRequirement(name = "scribblerblogs-api")
    public ResponseEntity<ProfileDTO> profile(Authentication authentication) {
        String email = authentication.getName();
        Account account = accountService.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
        ProfileDTO profileDTO = new ProfileDTO(account.getId(), account.getEmail(), account.getAuthorities());
        return ResponseEntity.ok(profileDTO);
    }

    @PutMapping(value = "/profile/update-password", produces = "application/json", consumes = "application/json")
    @ApiResponse(responseCode = "200", description = "User Profile")
    @ApiResponse(responseCode = "401", description = "Token missing")
    @ApiResponse(responseCode = "403", description = "Token Error")
    @Operation(summary = "Update profile")
    @SecurityRequirement(name = "scribblerblogs-api")
    public AccountViewDTO update_password(@Valid @RequestBody PasswordDTO passwordDTO, Authentication authentication) {
        String email = authentication.getName();
        Account account = accountService.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
        account.setPassword(passwordEncoder.encode(passwordDTO.getPassword()));
        accountService.save(account);
        return new AccountViewDTO(account.getId(), account.getEmail(), account.getAuthorities());
    }

    @DeleteMapping(value = "/profile/delete")
    @ApiResponse(responseCode = "200", description = "User Profile")
    @ApiResponse(responseCode = "401", description = "Token missing")
    @ApiResponse(responseCode = "403", description = "Token Error")
    @Operation(summary = "Delete profile")
    @SecurityRequirement(name = "scribblerblogs-api") 
    public ResponseEntity<String> delete_profile(Authentication authentication) {
        try {
            String email = authentication.getName();
            Optional<Account> optionalAccount = accountService.findByEmail(email);

            if (optionalAccount.isPresent()) {
                Account account = optionalAccount.get();
                
                // ✅ CASCADE DELETE: Wipe all albums & photos first
                for (Album album : albumService.findByAccount_id(account.getId())) {
                    for (Photo photo : photoService.findByAlbumId(album.getId())) {
                        photoService.delete(photo);
                    }
                    albumService.delete(album);
                    String albumFolderPath = "src\\main\\resources\\static\\uploads\\" + album.getId();
                    File folderToDelete = new File(albumFolderPath);
                    if (folderToDelete.exists()) FileSystemUtils.deleteRecursively(folderToDelete);
                }

                accountService.deleteByID(account.getId());
                return ResponseEntity.ok("User Deleted");
            }
            return new ResponseEntity<>("User not found", HttpStatus.BAD_REQUEST);
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error deleting profile.");
        }
    } 
    
    @DeleteMapping(value = "/users/{user_id}/delete")
    @ApiResponse(responseCode = "200", description = "User Deleted by Admin")
    @ApiResponse(responseCode = "401", description = "Token missing")
    @ApiResponse(responseCode = "403", description = "Token Error / Not Admin")
    @Operation(summary = "Delete user by ID (Admin Only)")
    @SecurityRequirement(name = "scribblerblogs-api")
    public ResponseEntity<String> delete_user_by_admin(@PathVariable long user_id) {
        try {
            // ✅ CASCADE DELETE: Wipe all albums & photos first
            for (Album album : albumService.findByAccount_id(user_id)) {
                for (Photo photo : photoService.findByAlbumId(album.getId())) {
                    photoService.delete(photo);
                }
                albumService.delete(album);
                String albumFolderPath = "src\\main\\resources\\static\\uploads\\" + album.getId();
                File folderToDelete = new File(albumFolderPath);
                if (folderToDelete.exists()) FileSystemUtils.deleteRecursively(folderToDelete);
            }

            accountService.deleteByID(user_id);
            return ResponseEntity.ok("User " + user_id + " has been successfully deleted by Admin.");
        } catch (IllegalStateException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Error deleting user.");
        }
    }
}