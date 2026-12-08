package com.medicare.identity.adapter.in.web;

import com.medicare.identity.application.usecase.*;
import com.medicare.identity.application.model.SessionIdentity;
import com.medicare.identity.domain.Account;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.Set;

@RestController @RequestMapping("/api/v1/auth")
public class AuthController {
    private final RegisterPatient register; private final Login login; private final Logout logout;
    public AuthController(RegisterPatient register,Login login,Logout logout) { this.register=register; this.login=login; this.logout=logout; }
    public record Registration(String email,String fullName,String password) {
        @Override public String toString() { return "Registration[redacted]"; }
    }
    public record LoginRequest(String email,String password) {
        @Override public String toString() { return "LoginRequest[redacted]"; }
    }
    public record IdentityView(long id,String email,String fullName,Set<String> roles) {
        static IdentityView of(Account a) { return new IdentityView(a.id(),a.email(),a.fullName(),a.roles()); }
        static IdentityView of(SessionIdentity a) { return new IdentityView(a.id(),a.email(),a.fullName(),a.roles()); }
    }
    public record LoginView(String token,String tokenType,Instant expiresAt,IdentityView identity) {
        @Override public String toString() { return "LoginView[redacted]"; }
    }
    public record CurrentIdentity(long id,String email,String fullName,Set<String> roles,Instant expiresAt) {}
    @PostMapping("/register") public ResponseEntity<IdentityView> register(@RequestBody Registration body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(IdentityView.of(register.execute(body.email(),body.fullName(),body.password())));
    }
    @PostMapping("/login") public LoginView login(@RequestBody LoginRequest body) {
        var result=login.execute(body.email(),body.password());
        return new LoginView(result.token(),"Bearer",result.identity().expiresAt(),IdentityView.of(result.identity()));
    }
    @GetMapping("/me") public CurrentIdentity me(@AuthenticationPrincipal SessionIdentity identity) {
        return new CurrentIdentity(identity.id(),identity.email(),identity.fullName(),identity.roles(),identity.expiresAt());
    }
    @PostMapping("/logout") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@AuthenticationPrincipal SessionIdentity identity) { logout.execute(identity); }
}
