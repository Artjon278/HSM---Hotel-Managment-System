package com.hms.api.account;

import com.hms.api.business.BusinessService;
import com.hms.api.business.BusinessService.BusinessSummary;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
class AccountController {

    record Registration(
            @NotNull UUID id,
            @NotBlank(message = "Shkruaj emrin tënd.") @Size(max = 100, message = "Emri është shumë i gjatë.") String name,
            @NotBlank(message = "Shkruaj email-in.") @Email(message = "Email-i nuk duket i saktë.")
            @Size(max = 254, message = "Email-i është shumë i gjatë.") String email,
            @NotNull(message = "Shkruaj një fjalëkalim.")
            @Size(min = 8, message = "Fjalëkalimi duhet të ketë të paktën 8 shenja.") String password) {
    }

    record Confirmation(@NotNull UUID id, @NotBlank(message = "Shkruaj kodin.") @Size(max = 10) String code) {
    }

    record SignIn(@NotBlank(message = "Shkruaj email-in.") String email,
                  @NotBlank(message = "Shkruaj fjalëkalimin.") String password) {
    }

    record Me(String name, String email, List<BusinessSummary> businesses) {
    }

    private final AccountService accounts;
    private final SessionService sessions;
    private final BusinessService businesses;

    AccountController(AccountService accounts, SessionService sessions, BusinessService businesses) {
        this.accounts = accounts;
        this.sessions = sessions;
        this.businesses = businesses;
    }

    @PostMapping("/registrations")
    @ResponseStatus(HttpStatus.ACCEPTED)
    void register(@Valid @RequestBody Registration body) {
        accounts.register(body.id(), body.name(), body.email(), body.password());
    }

    @PostMapping("/registrations/confirm")
    ResponseEntity<Void> confirm(@Valid @RequestBody Confirmation body) {
        return withCookie(sessions.start(accounts.confirm(body.id(), body.code().trim())));
    }

    @PostMapping("/session")
    ResponseEntity<Void> signIn(@Valid @RequestBody SignIn body) {
        return withCookie(sessions.start(accounts.signIn(body.email(), body.password())));
    }

    @PostMapping("/session/end")
    ResponseEntity<Void> signOut(HttpServletRequest request) {
        return withCookie(sessions.end(request));
    }

    @GetMapping("/me")
    Me me(CurrentUser user) {
        return new Me(user.name(), user.email(), businesses.listFor(user));
    }

    private static ResponseEntity<Void> withCookie(ResponseCookie cookie) {
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, cookie.toString()).build();
    }
}
