package com.cinema.security;

import com.cinema.model.AdminUser;
import com.cinema.model.UserRole;
import com.cinema.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Автоматически создаёт первого администратора,
 * если в базе данных ещё нет пользователя с ролью ADMIN.
 */
@Component
@RequiredArgsConstructor
public class BootstrapAdminRunner implements CommandLineRunner {

    private static final Logger log =
            LoggerFactory.getLogger(BootstrapAdminRunner.class);

    private static final String ADMIN_LOGIN = "admin";
    private static final String ADMIN_PASSWORD = "admin";
    private static final String ADMIN_EMAIL = "admin@cinema.local";

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        if (!users.findByRole(UserRole.ADMIN).isEmpty()) {
            log.info("Администратор уже существует. Создание пропущено.");
            return;
        }

        if (users.existsById(ADMIN_LOGIN)) {
            throw new IllegalStateException(
                    "Невозможно создать администратора: логин 'admin' уже занят пользователем другой роли."
            );
        }

        AdminUser admin = new AdminUser(
                ADMIN_LOGIN,
                passwordEncoder.encode(ADMIN_PASSWORD),
                "Администратор",
                "Администратор",
                ADMIN_EMAIL
        );

        users.save(admin);
        log.info("Первоначальный администратор успешно создан. Логин: {}", ADMIN_LOGIN);
    }
}
