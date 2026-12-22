package in.asmj.ride.web;

import in.asmj.ride.model.AgentVehicleAuthorization;
import in.asmj.ride.model.RentalVoucher;
import in.asmj.ride.model.UserAccount;
import in.asmj.ride.model.Vehicle;
import in.asmj.ride.repo.AgentVehicleAuthorizationRepository;
import in.asmj.ride.repo.RentalVoucherRepository;
import in.asmj.ride.repo.UserAccountRepository;
import in.asmj.ride.repo.VehicleRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.Instant;
import java.util.*;

@Controller
public class AdminVehicleAssociationsController {
    private final VehicleRepository vehicles;
    private final UserAccountRepository users;
    private final AgentVehicleAuthorizationRepository authorizations;
    private final RentalVoucherRepository vouchers;

    public AdminVehicleAssociationsController(VehicleRepository vehicles, UserAccountRepository users,
            AgentVehicleAuthorizationRepository authorizations, RentalVoucherRepository vouchers) {
        this.vehicles = vehicles;
        this.users = users;
        this.authorizations = authorizations;
        this.vouchers = vouchers;
    }

    @GetMapping("/admin/vehicle-associations")
    public String dashboard(Authentication authentication, Model model) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN);
        }
        UserAccount actor = users.findByEmailIgnoreCase(authentication.getName()).orElseThrow();
        if (!actor.hasGrantedRole("ADMIN")) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN);
        }

        Map<String, UserAccount> accountCache = new HashMap<>();
        List<AgentVehicleAuthorization> approvedAuthorizations = authorizations.findAll().stream()
                .filter(a -> "APPROVED".equalsIgnoreCase(a.getStatus())).toList();
        List<RentalVoucher> campaigns = vouchers.findAll().stream()
                .filter(RentalVoucher::isAdminCampaign)
                .filter(v -> "ACTIVE".equalsIgnoreCase(v.getStatus()))
                .filter(v -> v.getStartsAt() == null || !v.getStartsAt().isAfter(Instant.now()))
                .filter(v -> v.getExpiresAt() == null || v.getExpiresAt().isAfter(Instant.now()))
                .toList();

        List<Map<String, Object>> rows = new ArrayList<>();
        List<Vehicle> allVehicles = vehicles.findAll();
        for (Vehicle vehicle : allVehicles) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("vehicle", vehicle);
            UserAccount owner = account(vehicle.getOwnerId(), accountCache);
            UserAccount assignedDriver = account(vehicle.getAssignedDriverId(), accountCache);
            UserAccount managingAgent = account(vehicle.getManagingAgentId(), accountCache);
            row.put("owner", owner);
            row.put("driver", assignedDriver);
            row.put("managingAgent", managingAgent);

            List<UserAccount> vehicleAgents = new ArrayList<>();
            if (managingAgent != null) vehicleAgents.add(managingAgent);
            for (AgentVehicleAuthorization authorization : approvedAuthorizations) {
                if (vehicle.getId().equals(authorization.getVehicleId())) {
                    UserAccount agent = account(authorization.getAgentId(), accountCache);
                    if (agent != null && vehicleAgents.stream().noneMatch(existing -> existing.getId().equals(agent.getId()))) {
                        vehicleAgents.add(agent);
                    }
                }
            }
            row.put("agents", vehicleAgents);

            Set<String> participantIds = new LinkedHashSet<>();
            if (owner != null) participantIds.add(owner.getId());
            if (assignedDriver != null) participantIds.add(assignedDriver.getId());
            for (UserAccount agent : vehicleAgents) participantIds.add(agent.getId());
            List<Map<String, Object>> applicableCoupons = new ArrayList<>();
            for (RentalVoucher campaign : campaigns) {
                // Admin campaigns are provider-consent based, not tied to a frozen vehicle-ID snapshot.
                // This keeps existing accepted campaigns valid when a vehicle record is re-saved or associations change.
                List<String> acceptedBy = participantIds.stream()
                        .filter(id -> hasAcceptedCampaignResponse(campaign, id, accountCache)).toList();
                if (acceptedBy.isEmpty()) continue;
                Map<String, Object> coupon = new LinkedHashMap<>();
                coupon.put("code", campaign.getCode());
                coupon.put("title", campaign.getTitle());
                coupon.put("discount", campaign.getDiscountValue() + ("PERCENT".equalsIgnoreCase(campaign.getDiscountType()) ? "% off" : " off"));
                coupon.put("acceptedBy", acceptedBy.stream().map(id -> displayName(account(id, accountCache))).toList());
                applicableCoupons.add(coupon);
            }
            row.put("coupons", applicableCoupons);
            row.put("ownerLabel", displayName(owner));
            row.put("driverLabel", displayName(assignedDriver));
            row.put("agentLabels", vehicleAgents.isEmpty() ? List.of("No travel agent linked") : vehicleAgents.stream().map(this::displayName).toList());
            rows.add(row);
        }
        rows.sort(Comparator.comparing(row -> {
            Vehicle v = (Vehicle) row.get("vehicle");
            return Objects.toString(v.getModel(), "").toLowerCase(Locale.ROOT);
        }));
        model.addAttribute("vehicleRows", rows);
        model.addAttribute("totalVehicles", allVehicles.size());
        model.addAttribute("approvedVehicles", allVehicles.stream().filter(v -> "APPROVED".equalsIgnoreCase(v.getStatus())).count());
        model.addAttribute("linkedDrivers", allVehicles.stream().filter(v -> v.getAssignedDriverId() != null && !v.getAssignedDriverId().isBlank()).count());
        model.addAttribute("linkedAgents", rows.stream().filter(r -> !((List<?>) r.get("agents")).isEmpty()).count());
        return "admin-vehicle-associations";
    }


    private boolean hasAcceptedCampaignResponse(RentalVoucher campaign, String providerId,
            Map<String, UserAccount> accountCache) {
        if (providerId == null || providerId.isBlank()) return false;
        if ("ACCEPTED".equalsIgnoreCase(Objects.toString(campaign.getProviderResponse(providerId), ""))) return true;
        UserAccount provider = account(providerId, accountCache);
        if (provider == null || provider.getEmail() == null || campaign.getProviderResponses() == null) return false;
        return campaign.getProviderResponses().entrySet().stream().anyMatch(entry ->
                entry.getKey() != null && entry.getKey().equalsIgnoreCase(provider.getEmail())
                        && "ACCEPTED".equalsIgnoreCase(Objects.toString(entry.getValue(), "")));
    }

    private UserAccount account(String id, Map<String, UserAccount> cache) {
        if (id == null || id.isBlank()) return null;
        if (!cache.containsKey(id)) cache.put(id, users.findById(id).orElse(null));
        return cache.get(id);
    }

    private String displayName(UserAccount account) {
        return account == null ? "Not linked" : Objects.toString(account.getName(), "Account")
                + (account.getEmail() == null || account.getEmail().isBlank() ? "" : " · " + account.getEmail());
    }
}
