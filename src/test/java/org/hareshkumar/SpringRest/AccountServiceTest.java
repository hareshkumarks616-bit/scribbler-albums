package org.hareshkumar.SpringRest;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.hareshkumar.SpringRest.model.Account;
import org.hareshkumar.SpringRest.repository.AccountRepository;
import org.hareshkumar.SpringRest.service.AccountService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @InjectMocks
    private AccountService accountService;

    @Test
    void deleteByID_shouldBlockDeletingMasterAdmin() {
        Account admin = new Account();
        admin.setId(1L);
        admin.setEmail("admin@admin.com");

        when(accountRepository.findById(1L)).thenReturn(Optional.of(admin));

        assertThrows(IllegalStateException.class, () -> accountService.deleteByID(1L));
        verify(accountRepository, never()).deleteById(1L);
    }

    @Test
    void deleteByID_shouldDeleteStandardUser() {
        Account user = new Account();
        user.setId(2L);
        user.setEmail("user@user.com");

        when(accountRepository.findById(2L)).thenReturn(Optional.of(user));

        accountService.deleteByID(2L);
        verify(accountRepository).deleteById(2L);
    }
}