package com.cinema.security;

import com.cinema.controller.FilmController;
import com.cinema.controller.SessionController;
import com.cinema.controller.TicketController;
import com.cinema.controller.UserController;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

import java.lang.reflect.Method;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/** Проверяет наличие заявленной матрицы ролей на REST-методах. */
class RolePolicyTest {

    @Test
    void filmWriteAndDeletePoliciesAreConfigured() {
        assertPolicy(FilmController.class, "create", "hasAnyRole('ADMIN', 'MANAGER')");
        assertPolicy(FilmController.class, "update", "hasAnyRole('ADMIN', 'MANAGER')");
        assertPolicy(FilmController.class, "delete", "hasRole('ADMIN')");
    }

    @Test
    void sessionWriteAndDeletePoliciesAreConfigured() {
        assertPolicy(SessionController.class, "create", "hasAnyRole('ADMIN', 'MANAGER')");
        assertPolicy(SessionController.class, "update", "hasAnyRole('ADMIN', 'MANAGER')");
        assertPolicy(SessionController.class, "delete", "hasRole('ADMIN')");
    }

    @Test
    void ticketPurchaseAndUserAdministrationPoliciesAreConfigured() {
        assertPolicy(TicketController.class, "buy", "hasAnyRole('ADMIN', 'MANAGER', 'CUSTOMER')");
        assertPolicy(UserController.class, "delete", "hasRole('ADMIN')");
        assertPolicy(UserController.class, "create", "hasRole('ADMIN')");
    }

    private void assertPolicy(Class<?> controller, String methodName, String expected) {
        Method method = Arrays.stream(controller.getDeclaredMethods())
                .filter(candidate -> candidate.getName().equals(methodName))
                .findFirst()
                .orElseThrow();
        PreAuthorize annotation = method.getAnnotation(PreAuthorize.class);
        assertNotNull(annotation, controller.getSimpleName() + "." + methodName + " must have @PreAuthorize");
        assertEquals(expected, annotation.value());
    }
}
