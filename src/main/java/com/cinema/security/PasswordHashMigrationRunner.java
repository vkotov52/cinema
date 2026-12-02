package com.cinema.security;

import com.cinema.model.User;
import com.cinema.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Однократно переводит ранее сохранённые открытые пароли на BCrypt при запуске приложения. */
@Component
@RequiredArgsConstructor
public class PasswordHashMigrationRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(PasswordHashMigrationRunner.class);

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        int migrated = 0;
        for (User user : users.findAll()) {
            if (!isBcryptHash(user.getPassword())) {
                user.setPassword(passwordEncoder.encode(user.getPassword()));
                migrated++;
            }
        }
        if (migrated > 0) {
            users.flush();
            log.warn("Выполнено BCrypt-хеширование ранее сохранённых паролей: {}", migrated);
        } else {
            log.info("Проверка паролей завершена: все пароли уже имеют формат BCrypt");
        }
    }

    private boolean isBcryptHash(String password) {
        return password != null && password.matches("^\\$2[aby]\\$[0-9]{2}\\$.*");
    }
}
