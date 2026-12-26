// Nuevo para P3 con ayuda de ChatGPT.
package es.deusto.sd.ecoembes.client.controller;

import java.time.LocalDate;
import java.util.List;

import jakarta.servlet.http.HttpSession;

import org.springframework.format.annotation.DateTimeFormat;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import es.deusto.sd.ecoembes.client.dto.AssignmentDTO;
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

    @GetMapping("/containers")
    public String containers(HttpSession session, Model model) {
        Long token = (Long) session.getAttribute("token");
        if (token == null) {
            return "redirect:/login";
        }
        try {
            model.addAttribute("containers", serviceProxy.getContainers(token));
        } catch (ServiceProxyException e) {
            if (e.getStatus() == 401) {
                session.invalidate();
                return "redirect:/login";
            }
            model.addAttribute("error", e.getMessage());
        }
        return "containers";
    }

    @PostMapping("/containers")
    public String createContainer(@RequestParam("id") String id, @RequestParam("address") String address,
            @RequestParam("postalCode") String postalCode, @RequestParam("capacity") int capacity,
            HttpSession session, RedirectAttributes redirectAttributes) {
        Long token = (Long) session.getAttribute("token");
        if (token == null) {
            return "redirect:/login";
        }
        try {
            serviceProxy.createContainer(id, address, postalCode, capacity, token);
            redirectAttributes.addFlashAttribute("success", "Contenedor registrado.");
        } catch (ServiceProxyException e) {
            if (e.getStatus() == 401) {
                session.invalidate();
                return "redirect:/login";
            }
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/containers";
    }

    @GetMapping("/zones")
    public String zones(@RequestParam(name = "postalCode", required = false) String postalCode,
            @RequestParam(name = "date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            HttpSession session, Model model) {
        Long token = (Long) session.getAttribute("token");
        if (token == null) {
            return "redirect:/login";
        }
        if (date == null) {
            date = LocalDate.now();
        }
        model.addAttribute("postalCode", postalCode);
        model.addAttribute("date", date);
        if (postalCode != null && !postalCode.isBlank()) {
            try {
                model.addAttribute("containers", serviceProxy.getContainersByZone(postalCode, date, token));
            } catch (ServiceProxyException e) {
                if (e.getStatus() == 401) {
                    session.invalidate();
                    return "redirect:/login";
                }
                model.addAttribute("error", e.getMessage());
            }
        }
        return "zones";
    }

    @GetMapping("/readings")
    public String readings(@RequestParam(name = "containerId", required = false) String containerId,
            @RequestParam(name = "from", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(name = "to", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            HttpSession session, Model model) {
        Long token = (Long) session.getAttribute("token");
        if (token == null) {
            return "redirect:/login";
        }
        if (from == null) {
            from = LocalDate.now().minusDays(7);
        }
        if (to == null) {
            to = LocalDate.now();
        }
        model.addAttribute("containerId", containerId);
        model.addAttribute("from", from);
        model.addAttribute("to", to);
        try {
            model.addAttribute("containers", serviceProxy.getContainers(token));
            if (containerId != null && !containerId.isBlank()) {
                model.addAttribute("readings", serviceProxy.getContainerReadings(containerId, from, to, token));
            }
        } catch (ServiceProxyException e) {
            if (e.getStatus() == 401) {
                session.invalidate();
                return "redirect:/login";
            }
            model.addAttribute("error", e.getMessage());
        }
        return "readings";
    }

    @GetMapping("/plants")
    public String plants(@RequestParam(name = "plantId", required = false) String plantId,
            @RequestParam(name = "date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            HttpSession session, Model model) {
        Long token = (Long) session.getAttribute("token");
        if (token == null) {
            return "redirect:/login";
        }
        if (date == null) {
            date = LocalDate.now();
        }
        model.addAttribute("plantId", plantId);
        model.addAttribute("date", date);
        try {
            model.addAttribute("plants", serviceProxy.getPlants(token));
            if (plantId != null && !plantId.isBlank()) {
                model.addAttribute("capacity", serviceProxy.getPlantCapacity(plantId, date, token));
            }
        } catch (ServiceProxyException e) {
            if (e.getStatus() == 401) {
                session.invalidate();
                return "redirect:/login";
            }
            model.addAttribute("error", e.getMessage());
        }
        return "plants";
    }

    @GetMapping("/assignments")
    public String assignments(@RequestParam(name = "plantId", required = false) String plantId,
            @RequestParam(name = "date", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            HttpSession session, Model model) {
        Long token = (Long) session.getAttribute("token");
        if (token == null) {
            return "redirect:/login";
        }
        if (date == null) {
            date = LocalDate.now();
        }
        model.addAttribute("plantId", plantId);
        model.addAttribute("date", date);
        try {
            model.addAttribute("plants", serviceProxy.getPlants(token));
            if (plantId != null && !plantId.isBlank()) {
                model.addAttribute("assignments", serviceProxy.getAssignments(plantId, date, token));
                model.addAttribute("capacity", serviceProxy.getPlantCapacity(plantId, date, token));
                model.addAttribute("containers", serviceProxy.getContainers(token));
            }
        } catch (ServiceProxyException e) {
            if (e.getStatus() == 401) {
                session.invalidate();
                return "redirect:/login";
            }
            model.addAttribute("error", e.getMessage());
        }
        return "assignments";
    }

    @PostMapping("/assignments")
    public String assignContainers(@RequestParam("plantId") String plantId,
            @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(name = "containerIds", required = false) List<String> containerIds,
            HttpSession session, RedirectAttributes redirectAttributes) {
        Long token = (Long) session.getAttribute("token");
        if (token == null) {
            return "redirect:/login";
        }
        try {
            AssignmentDTO assignment = serviceProxy.assignContainers(plantId, date, containerIds, token);
            redirectAttributes.addFlashAttribute("success", "Asignación " + assignment.id()
                    + " registrada: " + assignment.containerCount() + " contenedores, "
                    + assignment.totalPackages() + " envases. El servidor tramita el aviso a la planta.");
        } catch (ServiceProxyException e) {
            if (e.getStatus() == 401) {
                session.invalidate();
                return "redirect:/login";
            }
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        redirectAttributes.addAttribute("plantId", plantId);
        redirectAttributes.addAttribute("date", date.toString());
        return "redirect:/assignments";
    }
}
