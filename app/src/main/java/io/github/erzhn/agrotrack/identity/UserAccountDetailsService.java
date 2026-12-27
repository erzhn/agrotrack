package io.github.erzhn.agrotrack.identity;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/** Рассказывает Spring Security, где искать сотрудника по логину. */
@Service
class UserAccountDetailsService implements UserDetailsService {

    private final UserAccountRepository users;

    UserAccountDetailsService(UserAccountRepository users) {
        this.users = users;
    }

    @Override
    public UserDetails loadUserByUsername(String login) {
        UserAccount account = users.findByLogin(UserAccount.normalizeLogin(login))
                .orElseThrow(() -> new UsernameNotFoundException("Учётная запись не найдена"));

        return User.withUsername(account.getLogin())
                .password(account.getPasswordHash())
                .roles(account.getRole().name())
                .disabled(!account.isEnabled())
                .build();
    }
}
