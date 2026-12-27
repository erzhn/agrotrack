package io.github.erzhn.agrotrack.identity;

import io.github.erzhn.agrotrack.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;

@IntegrationTest
class InitialUsersCreatorTest {

    @Autowired
    private InitialUsersCreator creator;

    @Autowired
    private UserAccountRepository users;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void createsBothAccountsWithTheirRoles() {
        assertThat(users.findByLogin("admin")).get()
                .extracting(UserAccount::getRole).isEqualTo(Role.ADMIN);
        assertThat(users.findByLogin("dispatcher")).get()
                .extracting(UserAccount::getRole).isEqualTo(Role.DISPATCHER);
    }

    @Test
    void storesHashInsteadOfPassword() {
        String hash = users.findByLogin("admin").orElseThrow().getPasswordHash();

        assertThat(hash).isNotEqualTo("admin-test-password");
        assertThat(passwordEncoder.matches("admin-test-password", hash)).isTrue();
    }

    @Test
    void secondStartDoesNotCreateDuplicates() {
        creator.run(new DefaultApplicationArguments());

        assertThat(users.count()).isEqualTo(2);
    }

    @Test
    void passwordIsHiddenInLogs() {
        var account = new InitialUsersProperties.Account("admin", "very-secret-password");

        assertThat(account.toString()).doesNotContain("very-secret-password");
    }
}
