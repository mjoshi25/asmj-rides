package in.asmj.ride.web;

import in.asmj.ride.model.AdminAuditLog;
import in.asmj.ride.model.UserAccount;
import in.asmj.ride.model.Vehicle;
import in.asmj.ride.repo.AdminAuditLogRepository;
import in.asmj.ride.repo.UserAccountRepository;
import in.asmj.ride.repo.VehicleRepository;
import in.asmj.ride.service.DemoDataSeeder;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import java.util.Comparator;

@Controller
public class AdminDemoDataController {
    private final UserAccountRepository users;
    private final VehicleRepository vehicles;
    private final AdminAuditLogRepository audit;
    private final DemoDataSeeder seeder;
    private final boolean demoSeedEnabled;
    private final boolean demoSeedPasswordConfigured;

    public AdminDemoDataController(UserAccountRepository users, VehicleRepository vehicles, AdminAuditLogRepository audit, DemoDataSeeder seeder,
                                   @Value("${demo.seed.enabled:false}") boolean demoSeedEnabled,
                                   @Value("${demo.seed.password:}") String demoSeedPassword) {
        this.users = users; this.vehicles = vehicles; this.audit = audit; this.seeder = seeder;
        this.demoSeedEnabled = demoSeedEnabled; this.demoSeedPasswordConfigured = demoSeedPassword != null && demoSeedPassword.length() >= 12;
    }

    @GetMapping("/admin/demo-data")
    public String demoData(Model model) {
        var demoUsers = users.findAll().stream().filter(UserAccount::isSeededDemoData)
                .sorted(Comparator.comparing(UserAccount::getRole).thenComparing(UserAccount::getName, Comparator.nullsLast(String::compareToIgnoreCase))).toList();
        var demoVehicles = vehicles.findAll().stream().filter(Vehicle::isSeededDemoData)
                .sorted(Comparator.comparing(Vehicle::getRegistrationNumber, Comparator.nullsLast(String::compareToIgnoreCase))).toList();
        model.addAttribute("demoSeedEnabled", demoSeedEnabled);
        model.addAttribute("demoSeedPasswordConfigured", demoSeedPasswordConfigured);
        model.addAttribute("demoUsers", demoUsers);
        model.addAttribute("demoVehicles", demoVehicles);
        model.addAttribute("activeUsers", demoUsers.stream().filter(u -> !"SUSPENDED".equals(u.getStatus())).count());
        model.addAttribute("activeVehicles", demoVehicles.stream().filter(v -> !"SUSPENDED".equals(v.getStatus()) && "ACTIVE".equals(v.getOperationalStatus())).count());
        return "admin-demo-data";
    }


    @PostMapping("/admin/demo-data/seed")
    public String seedNow(Authentication auth) {
        try {
            seeder.seedNow();
            log(auth, "DEMO_DATA_SEEDED", "DEMO_DATA", "ALL", "Seed routine completed: 4 fleet owners, 4 drivers, 3 customers and 8 vehicles.");
            return "redirect:/admin/demo-data?seeded=success";
        } catch (RuntimeException ex) {
            String message = ex.getMessage() == null ? "Unknown seeding error" : ex.getMessage();
            return "redirect:/admin/demo-data?seeded=error&reason=" + java.net.URLEncoder.encode(message, java.nio.charset.StandardCharsets.UTF_8);
        }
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
