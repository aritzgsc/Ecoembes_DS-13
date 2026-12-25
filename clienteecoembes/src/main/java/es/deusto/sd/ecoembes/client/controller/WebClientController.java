// Nuevo para P3 con ayuda de ChatGPT.
package es.deusto.sd.ecoembes.client.controller;

import jakarta.servlet.http.HttpSession;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import es.deusto.sd.ecoembes.client.proxy.IEcoembesServiceProxy;
import es.deusto.sd.ecoembes.client.proxy.ServiceProxyException;

/** Recibe las acciones de la web y delega las operaciones remotas en el proxy. */
@Controller
public class WebClientController {
    private final IEcoembesServiceProxy serviceProxy;

    public WebClientController(IEcoembesServiceProxy serviceProxy) {
        this.serviceProxy = serviceProxy;
    }

    @GetMapping("/")
    public String home(HttpSession session) {
        return session.getAttribute("token") == null ? "redirect:/login" : "home";
    }

    @GetMapping("/login")
    public String loginForm(HttpSession session) {
        return session.getAttribute("token") == null ? "login" : "redirect:/";
    }

    @PostMapping("/login")
    public String login(@RequestParam("email") String email, @RequestParam("password") String password,
            HttpSession session, RedirectAttributes redirectAttributes) {
        try {
            long token = serviceProxy.login(email, password);
            session.setAttribute("token", token);
            session.setAttribute("email", email);
            return "redirect:/";
        } catch (ServiceProxyException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/login";
        }
    }

    @PostMapping("/logout")
    public String logout(HttpSession session, RedirectAttributes redirectAttributes) {
        Long token = (Long) session.getAttribute("token");
        try {
            if (token != null) {
                serviceProxy.logout(token);
            }
        } catch (ServiceProxyException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        } finally {
            session.invalidate();
        }
        return "redirect:/login";
    }
}
