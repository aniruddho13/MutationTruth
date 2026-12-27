package org.mutationtruth;

import static org.springframework.http.HttpStatus.*;

import jakarta.persistence.*;
import jakarta.servlet.http.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.security.Principal;
import java.util.*;
import org.springframework.boot.*;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@SpringBootApplication(
    exclude =
        org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration
            .class)
public class Application {
  public static void main(String[] args) {
    SpringApplication.run(Application.class, args);
  }

  @Bean
  SecurityFilterChain security(HttpSecurity http) throws Exception {
    // No cross-origin requests. A custom header is mandatory on every state change.
    return http.csrf(c -> c.disable())
        .logout(l -> l.disable())
        .authorizeHttpRequests(
            a ->
                a.dispatcherTypeMatchers(
                        jakarta.servlet.DispatcherType.ASYNC, jakarta.servlet.DispatcherType.ERROR)
                    .permitAll()
                    .requestMatchers(
                        r ->
                            !Set.of("GET", "HEAD", "OPTIONS").contains(r.getMethod())
                                && !"1".equals(r.getHeader("X-MutationTruth")))
                    .denyAll()
                    .requestMatchers(
                        "/api/auth/login",
                        "/api/auth/register",
                        "/api/health",
                        "/swagger-ui/**",
                        "/swagger-ui.html",
                        "/v3/api-docs/**",
                        "/error")
                    .permitAll()
                    .anyRequest()
                    .authenticated())
        .exceptionHandling(e -> e.authenticationEntryPoint((r, s, x) -> s.sendError(401)))
        .build();
  }
}

@Entity
@Table(name = "users")
class Account {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  Long id;

  String username;
  String passwordHash;
}

interface Accounts extends JpaRepository<Account, Long> {
  Optional<Account> findByUsername(String username);
}

@RestController
@RequestMapping("/api/auth")
class Auth {
  final Accounts accounts;
  final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(11);

  Auth(Accounts a) {
    accounts = a;
  }

  record Login(
      @Pattern(regexp = "[A-Za-z0-9._-]{3,48}") @NotNull String username,
      @NotNull @Size(min = 8, max = 64) String password) {}

  @PostMapping({"/register", "/login"})
  Map<String, Object> login(
      @RequestBody @Valid Login form, HttpServletRequest req, HttpServletResponse res) {
    Account a;
    if (form.password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72)
      throw new ResponseStatusException(BAD_REQUEST, "Password exceeds 72 bytes");
    if (req.getRequestURI().endsWith("register")) {
      a = new Account();
      a.username = form.username;
      a.passwordHash = encoder.encode(form.password);
      accounts.saveAndFlush(a);
    } else {
      a = accounts.findByUsername(form.username).orElse(null);
      if (a == null || !encoder.matches(form.password, a.passwordHash))
        throw new ResponseStatusException(UNAUTHORIZED, "Invalid sign in");
    }
    if (req.getSession(false) != null) req.getSession().invalidate();
    var context = SecurityContextHolder.createEmptyContext();
    context.setAuthentication(
        new UsernamePasswordAuthenticationToken(
            a.id.toString(), null, AuthorityUtils.createAuthorityList("ROLE_USER")));
    new HttpSessionSecurityContextRepository().saveContext(context, req, res);
    return Map.of("username", a.username);
  }

  @GetMapping("/me")
  Map<String, String> me(Principal p) {
    return Map.of("username", accounts.findById(Long.valueOf(p.getName())).orElseThrow().username);
  }

  @PostMapping("/logout")
  void logout(HttpSession s) {
    s.invalidate();
  }

  record Change(@NotBlank String current, @Size(min = 8, max = 64) @NotNull String replacement) {}

  @PostMapping("/password")
  void password(@RequestBody @Valid Change f, Principal p, HttpSession session) {
    var a = accounts.findById(Long.valueOf(p.getName())).orElseThrow();
    if (!encoder.matches(f.current, a.passwordHash)
        || f.replacement.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72)
      throw new ResponseStatusException(BAD_REQUEST, "Check current and new password");
    a.passwordHash = encoder.encode(f.replacement);
    accounts.save(a);
    session.invalidate();
  }
}

@RestControllerAdvice
class Errors {
  @ExceptionHandler(ResponseStatusException.class)
  org.springframework.http.ResponseEntity<?> status(ResponseStatusException e) {
    return org.springframework.http.ResponseEntity.status(e.getStatusCode())
        .body(Map.of("message", Objects.toString(e.getReason(), "Invalid request")));
  }

  @ExceptionHandler(org.springframework.dao.DataIntegrityViolationException.class)
  @ResponseStatus(CONFLICT)
  Map<String, String> conflict() {
    return Map.of("message", "Name in use or invalid record");
  }

  @ExceptionHandler({
    org.springframework.web.bind.MethodArgumentNotValidException.class,
    IllegalArgumentException.class
  })
  @ResponseStatus(BAD_REQUEST)
  Map<String, String> invalid() {
    return Map.of("message", "Check the fields and try again");
  }
}
