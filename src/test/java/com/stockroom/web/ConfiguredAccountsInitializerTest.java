package com.stockroom.web;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;

import com.stockroom.dto.Dtos.CreateUserRequest;
import com.stockroom.model.Role;
import com.stockroom.service.UserAdminService;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class ConfiguredAccountsInitializerTest {

    @Test
    void synchronizesConfiguredAdmin() {
        UserAdminService userAdminService = org.mockito.Mockito.mock(UserAdminService.class);

        withValidator(validator -> {
            ConfiguredAccountsInitializer initializer = new ConfiguredAccountsInitializer(
                    userAdminService, validator,
                    " Store Admin ", " admin@example.com ", "unique-password",
                    "", "", "");

            initializer.run();

            ArgumentCaptor<CreateUserRequest> request = ArgumentCaptor.forClass(CreateUserRequest.class);
            verify(userAdminService).synchronizeConfiguredUser(request.capture());
            assertEquals("Store Admin", request.getValue().name());
            assertEquals("admin@example.com", request.getValue().email());
            assertEquals("unique-password", request.getValue().password());
            assertEquals(Role.ADMIN, request.getValue().role());
        });
    }

    @Test
    void synchronizesExistingConfiguredAccountFromCurrentSettings() {
        UserAdminService userAdminService = org.mockito.Mockito.mock(UserAdminService.class);

        withValidator(validator -> {
            ConfiguredAccountsInitializer initializer = new ConfiguredAccountsInitializer(
                    userAdminService, validator,
                    "", "", "",
                    "Store Owner", "owner@example.com", "unique-password");

            initializer.run();

            verify(userAdminService).synchronizeConfiguredUser(org.mockito.ArgumentMatchers.any());
        });
    }

    @Test
    void createsConfiguredSuperAdminWithSuperAdminRole() {
        UserAdminService userAdminService = org.mockito.Mockito.mock(UserAdminService.class);

        withValidator(validator -> {
            ConfiguredAccountsInitializer initializer = new ConfiguredAccountsInitializer(
                    userAdminService, validator,
                    "", "", "",
                    "Store Owner", "owner@example.com", "unique-password");

            initializer.run();

            ArgumentCaptor<CreateUserRequest> request = ArgumentCaptor.forClass(CreateUserRequest.class);
            verify(userAdminService).synchronizeConfiguredUser(request.capture());
            assertEquals(Role.SUPER_ADMIN, request.getValue().role());
        });
    }

    @Test
    void rejectsPartiallyConfiguredAccount() {
        UserAdminService userAdminService = org.mockito.Mockito.mock(UserAdminService.class);

        withValidator(validator -> {
            ConfiguredAccountsInitializer initializer = new ConfiguredAccountsInitializer(
                    userAdminService, validator,
                    "Store Admin", "admin@example.com", "",
                    "", "", "");

            assertThrows(IllegalStateException.class, initializer::run);
            verify(userAdminService, org.mockito.Mockito.never()).synchronizeConfiguredUser(org.mockito.ArgumentMatchers.any());
        });
    }

    private void withValidator(java.util.function.Consumer<jakarta.validation.Validator> test) {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            test.accept(factory.getValidator());
        }
    }
}
