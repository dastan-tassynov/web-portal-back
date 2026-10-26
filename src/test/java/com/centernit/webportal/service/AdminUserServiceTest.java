package com.centernit.webportal.service;

import com.centernit.webportal.exception.ApiException;
import com.centernit.webportal.model.Role;
import com.centernit.webportal.model.User;
import com.centernit.webportal.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

/** Регрессия на эскалацию привилегий через смену роли. */
@ExtendWith(MockitoExtension.class)
class AdminUserServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @InjectMocks
    private AdminUserService service;

    @Test
    void superadminRoleCannotBeGrantedThroughApi() {
        User actor = user(1L, Role.ROLE_SUPERADMIN);
        assertThatThrownBy(() -> service.changeRole(actor, 2L, Role.ROLE_SUPERADMIN))
                .isInstanceOf(ApiException.class);
    }

    @Test
    void cannotChangeOwnRole() {
        User actor = user(1L, Role.ROLE_SUPERADMIN);
        when(userRepository.findById(1L)).thenReturn(Optional.of(actor));
        assertThatThrownBy(() -> service.changeRole(actor, 1L, Role.ROLE_USER))
                .isInstanceOf(ApiException.class);
    }

    @Test
    void cannotDemoteAnotherSuperadmin() {
        User actor = user(1L, Role.ROLE_SUPERADMIN);
        when(userRepository.findById(2L)).thenReturn(Optional.of(user(2L, Role.ROLE_SUPERADMIN)));
        assertThatThrownBy(() -> service.changeRole(actor, 2L, Role.ROLE_USER))
                .isInstanceOf(ApiException.class);
    }

    @Test
    void promotesRegularUserToAdmin() {
        User actor = user(1L, Role.ROLE_SUPERADMIN);
        User target = user(2L, Role.ROLE_USER);
        when(userRepository.findById(2L)).thenReturn(Optional.of(target));

        service.changeRole(actor, 2L, Role.ROLE_ADMIN);

        assertThat(target.getRoles()).containsExactly(Role.ROLE_ADMIN);
    }

    private static User user(Long id, Role role) {
        User user = new User();
        user.setId(id);
        user.setUsername("user" + id + "@test.kz");
        user.getRoles().add(role);
        return user;
    }
}
