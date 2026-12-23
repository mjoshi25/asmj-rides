package in.asmj.ride.web;

import in.asmj.ride.model.AdminAuditLog;
import in.asmj.ride.model.UserAccount;
import in.asmj.ride.model.Vehicle;
import in.asmj.ride.repo.AdminAuditLogRepository;
import in.asmj.ride.repo.UserAccountRepository;
import in.asmj.ride.repo.VehicleRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.Comparator;

@Controller
public class AdminDemoDataController {
    private final UserAccountRepository users;
    private final VehicleRepository vehicles;
    private final AdminAuditLogRepository audit;

    public AdminDemoDataController(UserAccountRepository users, VehicleRepository vehicles, AdminAuditLogRepository audit) {
        this.users = users; this.vehicles = vehicles; this.audit = audit;
    }

    @GetMapping("/admin/demo-data")
    public String demoData(Model model) {
        var demoUsers = users.findAll().stream().filter(UserAccount::isSeededDemoData)
                .sorted(Comparator.comparing(UserAccount::getRole).thenComparing(UserAccount::getName, Comparator.nullsLast(String::compareToIgnoreCase))).toList();
        var demoVehicles = vehicles.findAll().stream().filter(Vehicle::isSeededDemoData)
                .sorted(Comparator.comparing(Vehicle::getRegistrationNumber, Comparator.nullsLast(String::compareToIgnoreCase))).toList();
        model.addAttribute("demoUsers", demoUsers);
        model.addAttribute("demoVehicles", demoVehicles);
        model.addAttribute("activeUsers", demoUsers.stream().filter(u -> !"SUSPENDED".equals(u.getStatus())).count());
        model.addAttribute("activeVehicles", demoVehicles.stream().filter(v -> !"SUSPENDED".equals(v.getStatus()) && "ACTIVE".equals(v.getOperationalStatus())).count());
        return "admin-demo-data";
    }

    @PostMapping("/admin/demo-data/users/{id}/status")
    public String updateDemoUser(@PathVariable String id, @RequestParam boolean active, Authentication auth) {
        UserAccount user = users.findById(id).orElseThrow();
        if (!user.isSeededDemoData()) return "redirect:/admin/demo-data?error=not-demo";
        applyUserStatus(user, active); users.save(user);
        log(auth, active ? "DEMO_USER_ACTIVATED" : "DEMO_USER_DEACTIVATED", "USER", id, user.getEmail());
        return "redirect:/admin/demo-data?updated=user";
    }

    @PostMapping("/admin/demo-data/vehicles/{id}/status")
    public String updateDemoVehicle(@PathVariable String id, @RequestParam boolean active, Authentication auth) {
        Vehicle vehicle = vehicles.findById(id).orElseThrow();
        if (!vehicle.isSeededDemoData()) return "redirect:/admin/demo-data?error=not-demo";
        applyVehicleStatus(vehicle, active); vehicles.save(vehicle);
        log(auth, active ? "DEMO_VEHICLE_ACTIVATED" : "DEMO_VEHICLE_DEACTIVATED", "VEHICLE", id, vehicle.getRegistrationNumber());
        return "redirect:/admin/demo-data?updated=vehicle";
    }

    @PostMapping("/admin/demo-data/status-all")
    public String updateAll(@RequestParam boolean active, Authentication auth) {
        var demoUsers = users.findAll().stream().filter(UserAccount::isSeededDemoData).toList();
        var demoVehicles = vehicles.findAll().stream().filter(Vehicle::isSeededDemoData).toList();
        demoUsers.forEach(u -> { applyUserStatus(u, active); users.save(u); });
        demoVehicles.forEach(v -> { applyVehicleStatus(v, active); vehicles.save(v); });
        log(auth, active ? "ALL_DEMO_DATA_ACTIVATED" : "ALL_DEMO_DATA_DEACTIVATED", "DEMO_DATA", "ALL", "Users=" + demoUsers.size() + ", vehicles=" + demoVehicles.size());
        return "redirect:/admin/demo-data?updated=all";
    }

    private void applyUserStatus(UserAccount user, boolean active) {
        user.setStatus(active ? "APPROVED" : "SUSPENDED");
        if (user.hasRole("DRIVER")) user.setAvailable(active);
    }

    private void applyVehicleStatus(Vehicle vehicle, boolean active) {
        vehicle.setStatus(active ? "APPROVED" : "SUSPENDED");
        vehicle.setOperationalStatus(active ? "ACTIVE" : "BLOCKED");
    }

    private void log(Authentication auth, String action, String type, String id, String details) {
        AdminAuditLog entry = new AdminAuditLog();
        entry.setActorEmail(auth == null ? "admin" : auth.getName()); entry.setAction(action);
        entry.setTargetType(type); entry.setTargetId(id); entry.setDetails(details); entry.setCreatedAt(Instant.now());
        audit.save(entry);
    }
}
