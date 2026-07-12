package kr.ddokddok.user;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class MeController {

    private final UserRepository userRepository;

    @GetMapping("/api/me")
    public MeResponse me(Authentication authentication) {
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        String department = userRepository.findByEmail(authentication.getName())
                .map(User::getDepartment)
                .orElse(null);
        return new MeResponse(authentication.getName(), isAdmin ? "ADMIN" : "USER", department);
    }

    public record MeResponse(String email, String role, String department) {
    }
}
