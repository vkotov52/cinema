package com.cinema.controller;

import com.cinema.exception.ResourceNotFoundException;
import com.cinema.model.Ticket;
import com.cinema.model.TicketStatus;
import com.cinema.service.TicketService;
import io.swagger.v3.oas.annotations.Parameter;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** REST-контроллер для управления билетами. Обрабатывает поиск, покупку и удаление билетов. */
@RestController
@RequestMapping("/api/tickets")
@RequiredArgsConstructor
public class TicketController {

    private final TicketService service;

    /** Возвращает список билетов с фильтрацией по сеансу, статусу или покупателю (HTTP 200). */
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'CUSTOMER')")
    @GetMapping
    public List<Ticket> findAll(
            @RequestParam(required = false) String sessionCode,
            @RequestParam(required = false) TicketStatus status,
            @RequestParam(required = false) String customerLogin,
            @Parameter(hidden = true) @AuthenticationPrincipal UserDetails principal
    ) {
        boolean customer = principal.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_CUSTOMER"));

        if (customer) {
            if (customerLogin != null) {
                if (!customerLogin.equals(principal.getUsername())) {
                    throw new AccessDeniedException("Нельзя просматривать билеты другого пользователя");
                }
                return service.findByCustomer(principal.getUsername());
            }
            if (status != null && status != TicketStatus.AVAILABLE) {
                throw new AccessDeniedException("Покупатель может просматривать только свободные места");
            }
            return sessionCode == null
                    ? service.findByStatus(TicketStatus.AVAILABLE)
                    : service.findAvailable(sessionCode);
        }

        if (customerLogin != null) {
            return service.findByCustomer(customerLogin);
        }
        if (sessionCode != null && status == TicketStatus.AVAILABLE) {
            return service.findAvailable(sessionCode);
        }
        if (sessionCode != null) {
            return service.findBySession(sessionCode);
        }
        if (status != null) {
            return service.findByStatus(status);
        }
        return service.findAll();
    }

    /** Возвращает билет по конкретному месту в сеансе или выбрасывает ResourceNotFoundException (HTTP 200 / 404). */
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'CUSTOMER')")
    @GetMapping("/seat")
    public Ticket findBySeat(
            @RequestParam String sessionCode,
            @RequestParam int row,
            @RequestParam int seat,
            @Parameter(hidden = true) @AuthenticationPrincipal UserDetails principal
    ) {
        Ticket ticket = service.findBySeat(sessionCode, row, seat)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Место не найдено",
                        "Проверьте код сеанса, ряд и место."
                ));
        boolean customer = principal.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_CUSTOMER"));
        if (customer && ticket.getStatus() != TicketStatus.AVAILABLE) {
            throw new AccessDeniedException("Покупатель может просматривать только свободные места");
        }
        return ticket;
    }

    /** Возвращает билет по его номеру или выбрасывает ResourceNotFoundException (HTTP 200 / 404). */
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'CUSTOMER')")
    @GetMapping("/{number}")
    public Ticket findById(
            @PathVariable String number,
            @Parameter(hidden = true) @AuthenticationPrincipal UserDetails principal
    ) {
        Ticket ticket = service.findById(number);
        boolean customer = principal.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_CUSTOMER"));
        if (customer && ticket.getStatus() != TicketStatus.AVAILABLE
                && !principal.getUsername().equals(ticket.getCustomerLogin())) {
            throw new AccessDeniedException("Нельзя просматривать чужой билет");
        }
        return ticket;
    }

    /** Покупает билет по номеру и привязывает его к покупателю (HTTP 200). */
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'CUSTOMER')")
    @PostMapping("/{number}/purchase")
    public Ticket buy(
            @PathVariable String number,
            @Parameter(hidden = true) @AuthenticationPrincipal UserDetails principal
    ) {
        return service.buy(number, principal.getUsername());
    }

    /** Удаляет только свободный билет. Тело ответа пустое (HTTP 204 No Content). */
    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/{number}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String number) {
        service.deleteAvailable(number);
    }
}