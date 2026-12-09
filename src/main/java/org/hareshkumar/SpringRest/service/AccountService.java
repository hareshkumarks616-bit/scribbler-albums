package org.hareshkumar.SpringRest.service;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.hareshkumar.SpringRest.model.Account;
import org.hareshkumar.SpringRest.repository.AccountRepository;
import org.hareshkumar.SpringRest.util.constants.Authority;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

@Service
public class AccountService implements UserDetailsService { 

    private final AccountRepository accountRepository;

    AccountService(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    public Account save(Account account) {
        // Encoding is handled in the Controller/SeedData to prevent double-encoding
        if (account.getAuthorities() == null) {
            account.setAuthorities(Authority.USER.toString());
        }
        return accountRepository.save(account);
    }

    public List<Account> findall() {
        return accountRepository.findAll();
    }

    public Optional<Account> findByEmail(String email) {
        return accountRepository.findByEmail(email);
    }

    public Optional<Account> findByID(long id) {
        return accountRepository.findById(id);
    }

    // This is the SINGLE, secured delete method
    public void deleteByID(long id) {
        Optional<Account> account = accountRepository.findById(id);
        if (account.isPresent() && "admin@admin.com".equals(account.get().getEmail())) {
            throw new IllegalStateException("Cannot delete the system administrator account.");
        }
        accountRepository.deleteById(id);
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        Optional<Account> optionalAccount = accountRepository.findByEmail(email);
        if (!optionalAccount.isPresent()) {
            throw new UsernameNotFoundException("Account not found");
        }
        Account account = optionalAccount.get();

        // Properly split multiple authorities (e.g., "ROLE_ADMIN ROLE_USER")
        List<GrantedAuthority> grantedAuthorities = Arrays.stream(account.getAuthorities().split(" "))
                .map(SimpleGrantedAuthority::new)
                .collect(Collectors.toList());

        return new User(account.getEmail(), account.getPassword(), grantedAuthorities);
    }
}