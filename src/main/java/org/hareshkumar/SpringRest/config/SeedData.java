package org.hareshkumar.SpringRest.config;

import org.hareshkumar.SpringRest.model.Account;
import org.hareshkumar.SpringRest.service.AccountService;
import org.hareshkumar.SpringRest.util.constants.Authority;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.security.crypto.password.PasswordEncoder;

@Component
public class SeedData implements CommandLineRunner {

    private final AccountService accountService;
    private final PasswordEncoder passwordEncoder;

    // Injected PasswordEncoder for security
    public SeedData(AccountService accountService, PasswordEncoder passwordEncoder) {
        this.accountService = accountService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) throws Exception {
        
        // Defensive check: Only seed data if the database is empty or the user doesn't exist
        // Note: You may need to implement a 'findByEmail' method in your AccountService if you haven't already.
        // For this example, I'm assuming you have a way to check, or you can just rely on this block if testing with an in-memory DB.
        
        Account account01 = new Account();
        account01.setEmail("user@user.com");
        account01.setPassword(passwordEncoder.encode("pass987")); // Encoded!
        account01.setAuthorities(Authority.USER.toString());
        
        // Using a try-catch to prevent crash if data already exists, 
        // though checking via accountService.findByEmail() is cleaner.
        try {
            accountService.save(account01);
        } catch (Exception e) {
            System.out.println("User account already exists.");
        }

        Account account02 = new Account();
        account02.setEmail("admin@admin.com");
        account02.setPassword(passwordEncoder.encode("pass987")); // Encoded!
        account02.setAuthorities(Authority.ADMIN.toString() + " " + Authority.USER.toString());
        
        try {
            accountService.save(account02);
        } catch (Exception e) {
            System.out.println("Admin account already exists.");
        }
    }
}