package io.github.erzhn.agrotrack.identity;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** При запуске создаёт администратора и диспетчера, если их ещё нет. */
@Component
class InitialUsersCreator implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(InitialUsersCreator.class);

    private final InitialUsersProperties properties;
    private final UserAccountRepository users;
    private final PasswordEncoder passwordEncoder;

    InitialUsersCreator(InitialUsersProperties properties, UserAccountRepository users,
            PasswordEncoder passwordEncoder) {
        this.properties = properties;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        createIfMissing(properties.admin(), Role.ADMIN);
        createIfMissing(properties.dispatcher(), Role.DISPATCHER);
    }

    private void createIfMissing(InitialUsersProperties.Account account, Role role) {
        String login = UserAccount.normalizeLogin(account.login());
        if (users.existsByLogin(login)) {
            return;
        }
        users.save(new UserAccount(login, passwordEncoder.encode(account.password()), role));
        log.info("Создана учётная запись {} с ролью {}", login, role);
    }
}
