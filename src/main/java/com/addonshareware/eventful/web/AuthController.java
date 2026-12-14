package com.addonshareware.eventful.web;

import com.addonshareware.eventful.model.Organization;
import com.addonshareware.eventful.repo.OrganizationRepository;
import com.addonshareware.eventful.service.UploadService;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class AuthController {
    private final OrganizationRepository organizations; private final PasswordEncoder passwords; private final UploadService uploads;
    public AuthController(OrganizationRepository organizations,PasswordEncoder passwords,UploadService uploads) { this.organizations=organizations; this.passwords=passwords; this.uploads=uploads; }
    @GetMapping("/") public String home(HttpSession session) { return session.getAttribute("orgId")!=null?"redirect:/dashboard":"index"; }
    @GetMapping("/signup") public String signup() { return "signup"; }
    @PostMapping("/signup") public String create(@RequestParam String name,@RequestParam String email,@RequestParam String phone,@RequestParam String password,@RequestParam(defaultValue="") String description,@RequestParam(required=false) MultipartFile logo,HttpSession session,HttpServletRequest request,RedirectAttributes flash) {
        String cleanEmail=email.trim().toLowerCase();
        if(name.isBlank()||!cleanEmail.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")||password.length()<8) { flash.addFlashAttribute("error","Use an organization name, valid email, and password of at least 8 characters."); return "redirect:/signup"; }
        if(organizations.findByEmailIgnoreCase(cleanEmail).isPresent()) { flash.addFlashAttribute("error","That email already has a workspace. Please log in."); return "redirect:/signup"; }
        try { Organization o=new Organization(); o.name=name.trim(); o.email=cleanEmail; o.phone=phone.trim(); o.passwordHash=passwords.encode(password); o.description=description; o.logo=uploads.save(logo); organizations.save(o); request.changeSessionId(); session.setAttribute("orgId",o.id); return "redirect:/dashboard"; }
        catch(IllegalArgumentException ex) { flash.addFlashAttribute("error",ex.getMessage()); return "redirect:/signup"; }
        catch(Exception ex) { flash.addFlashAttribute("error","The account could not be created. Check the details and try again."); return "redirect:/signup"; }
    }
    @GetMapping("/login") public String login() { return "login"; }
    @PostMapping("/login") public String authenticate(@RequestParam String email,@RequestParam String password,HttpSession session,HttpServletRequest request,RedirectAttributes flash) {
        Organization o=organizations.findByEmailIgnoreCase(email.trim()).orElse(null);
        if(o==null||!passwords.matches(password,o.passwordHash)) { flash.addFlashAttribute("error","Email or password was not recognized."); return "redirect:/login"; }
        request.changeSessionId(); session.setAttribute("orgId",o.id); return "redirect:/dashboard";
    }
    @PostMapping("/logout") public String logout(HttpSession session) { session.invalidate(); return "redirect:/"; }
    static Organization current(HttpSession session,OrganizationRepository repo) {
        Object id=session.getAttribute("orgId");
        if(!(id instanceof Long orgId)) return null;
        return repo.findById(orgId).orElse(null);
    }
    static String requireLogin(HttpSession session) { return session.getAttribute("orgId")==null?"redirect:/login":null; }
}
