package kr.ddokddok.user;

import kr.ddokddok.org.seed.DefaultOrgTemplateLoader;
import kr.ddokddok.org.seed.TeamTemplate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
@RequiredArgsConstructor
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final DefaultOrgTemplateLoader defaultOrgTemplateLoader;

    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    @GetMapping("/signup")
    public String signupPage(Model model) {
        model.addAttribute("departments", departmentOptions());
        return "signup";
    }

    @PostMapping("/signup")
    public String signup(@ModelAttribute("email") String email,
                          @ModelAttribute("password") String password,
                          @ModelAttribute("passwordConfirm") String passwordConfirm,
                          @ModelAttribute("department") String department,
                          Model model) {
        email = email == null ? "" : email.trim();
        model.addAttribute("email", email);
        model.addAttribute("departments", departmentOptions());

        if (email.isBlank() || password == null || password.isBlank()) {
            model.addAttribute("error", "이메일과 비밀번호를 입력해 주세요.");
            return "signup";
        }
        if (password.length() < 4) {
            model.addAttribute("error", "비밀번호는 4자 이상이어야 합니다.");
            return "signup";
        }
        if (!password.equals(passwordConfirm)) {
            model.addAttribute("error", "비밀번호가 일치하지 않습니다.");
            return "signup";
        }
        if (department == null || department.isBlank()) {
            model.addAttribute("error", "소속 부서를 선택해 주세요.");
            return "signup";
        }
        if (userRepository.existsByEmail(email)) {
            model.addAttribute("error", "이미 가입된 이메일입니다.");
            return "signup";
        }

        boolean isFirstUser = userRepository.count() == 0;
        User user = new User(email, passwordEncoder.encode(password),
                isFirstUser ? User.Role.ADMIN : User.Role.USER, department);
        userRepository.save(user);

        return "redirect:/login?registered";
    }

    private List<String> departmentOptions() {
        return defaultOrgTemplateLoader.get().teams().stream().map(TeamTemplate::name).toList();
    }
}
