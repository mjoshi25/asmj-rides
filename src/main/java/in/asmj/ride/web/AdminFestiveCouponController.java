package in.asmj.ride.web;

import in.asmj.ride.model.RentalVoucher;
import in.asmj.ride.model.UserAccount;
import in.asmj.ride.model.Vehicle;
import in.asmj.ride.repo.RentalVoucherRepository;
import in.asmj.ride.repo.AgentVehicleAuthorizationRepository;
import in.asmj.ride.repo.UserAccountRepository;
import in.asmj.ride.repo.VehicleRepository;
import in.asmj.ride.service.RideNotificationService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;

@Controller
public class AdminFestiveCouponController {
    private final RentalVoucherRepository vouchers;
    private final UserAccountRepository users;
    private final VehicleRepository vehicles;
    private final RideNotificationService notifications;
    private final AgentVehicleAuthorizationRepository authorizations;

    public AdminFestiveCouponController(RentalVoucherRepository vouchers, UserAccountRepository users,
            VehicleRepository vehicles, RideNotificationService notifications, AgentVehicleAuthorizationRepository authorizations) {
        this.vouchers=vouchers; this.users=users; this.vehicles=vehicles; this.notifications=notifications; this.authorizations=authorizations;
    }

    private UserAccount admin(Authentication auth) {
        if (auth==null || !auth.isAuthenticated()) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN);
        UserAccount actor=users.findByEmailIgnoreCase(auth.getName()).orElseThrow();
        if (!actor.hasGrantedRole("ADMIN")) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN);
        return actor;
    }

    @GetMapping("/admin/rental-coupons")
    public String page(Authentication auth, Model model) {
        admin(auth);
        List<RentalVoucher> campaigns = vouchers.findAll().stream().filter(RentalVoucher::isAdminCampaign)
                .sorted(Comparator.comparing(RentalVoucher::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder()))).toList();
        model.addAttribute("campaigns", campaigns);

        // Build an admin-only recipient ledger from the exact IDs persisted on each campaign.
        // This shows who was actually invited, their account role, linked eligible vehicles and response.
        Map<String, List<Map<String, Object>>> campaignInvitees = new LinkedHashMap<>();
        Map<String, UserAccount> userCache = new HashMap<>();
        Map<String, Vehicle> vehicleCache = new HashMap<>();
        for (RentalVoucher campaign : campaigns) {
            List<Map<String, Object>> rows = new ArrayList<>();
            List<Vehicle> campaignVehicles = campaign.getVehicleIds() == null ? List.of() : campaign.getVehicleIds().stream()
                    .filter(Objects::nonNull).map(id -> vehicleCache.computeIfAbsent(id, key -> vehicles.findById(key).orElse(null)))
                    .filter(Objects::nonNull).toList();
            for (String inviteeId : campaign.getInvitedProviderIds()) {
                UserAccount invitee = userCache.computeIfAbsent(inviteeId, key -> users.findById(key).orElse(null));
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", inviteeId);
                row.put("name", invitee == null || invitee.getName() == null || invitee.getName().isBlank() ? "Account no longer available" : invitee.getName());
                row.put("email", invitee == null ? "—" : Objects.toString(invitee.getEmail(), "—"));
                row.put("mobile", invitee == null ? "—" : Objects.toString(invitee.getMobile(), "—"));
                row.put("roles", invitee == null ? "Unknown" : String.join(", ", invitee.getGrantedRoles().stream()
                        .filter(role -> List.of("FLEET_OWNER", "TRAVEL_AGENT", "DRIVER").contains(role)).toList()));
                row.put("accountStatus", invitee == null ? "NOT FOUND" : Objects.toString(invitee.getStatus(), "UNKNOWN"));
                row.put("response", Objects.toString(campaign.getProviderResponse(inviteeId), "PENDING"));
                List<String> linkedVehicles = campaignVehicles.stream().filter(v -> inviteeId.equals(v.getOwnerId())
                        || inviteeId.equals(v.getManagingAgentId()) || inviteeId.equals(v.getAssignedDriverId()))
                        .map(v -> Objects.toString(v.getModel(), "Vehicle") + " · " + Objects.toString(v.getCategory(), ""))
                        .distinct().toList();
                row.put("vehicles", linkedVehicles.isEmpty() ? "—" : String.join("; ", linkedVehicles));
                rows.add(row);
            }
            campaignInvitees.put(campaign.getId(), rows);
        }
        model.addAttribute("campaignInvitees", campaignInvitees);
        model.addAttribute("eligibleProviderCount", users.findAll().stream()
                .filter(u -> "APPROVED".equals(u.getStatus()) && (u.hasGrantedRole("FLEET_OWNER") || u.hasGrantedRole("TRAVEL_AGENT") || u.hasGrantedRole("DRIVER"))).count());
        return "admin-rental-coupons";
    }

    @PostMapping("/admin/rental-coupons/create")
    public String create(Authentication auth, @RequestParam String code, @RequestParam String title,
            @RequestParam(required=false) String description, @RequestParam String discountType,
            @RequestParam double discountValue, @RequestParam(defaultValue="0") double minimumBookingAmount,
            @RequestParam(defaultValue="0") double maximumDiscountAmount, @RequestParam(defaultValue="100") int maximumUses,
            @RequestParam(defaultValue="1") int maximumUsesPerCustomer, @RequestParam String startsAt,
            @RequestParam String expiresAt) {
        UserAccount actor=admin(auth);
        String normalized=code==null?"":code.trim().toUpperCase(Locale.ROOT);
        if (!normalized.matches("[A-Z0-9_-]{4,20}") || vouchers.findByCodeIgnoreCase(normalized).isPresent()
                || title==null || title.isBlank() || title.trim().length()>100
                || !List.of("PERCENT","FIXED").contains(discountType)
                || !Double.isFinite(discountValue) || discountValue<=0
                || ("PERCENT".equals(discountType) && discountValue>100)
                || !Double.isFinite(minimumBookingAmount) || minimumBookingAmount<0
                || !Double.isFinite(maximumDiscountAmount) || maximumDiscountAmount<0
                || maximumUses<1 || maximumUsesPerCustomer<1)
            return "redirect:/admin/rental-coupons?error=validation";
        Instant start, end;
        try {
            start=LocalDateTime.parse(startsAt).atZone(ZoneId.systemDefault()).toInstant();
            end=LocalDateTime.parse(expiresAt).atZone(ZoneId.systemDefault()).toInstant();
        } catch (Exception ex) { return "redirect:/admin/rental-coupons?error=dates"; }
        if (!end.isAfter(start)) return "redirect:/admin/rental-coupons?error=dates";

        List<Vehicle> eligibleVehicles=vehicles.findAll().stream()
                .filter(v -> "APPROVED".equals(v.getStatus()) && "ACTIVE".equals(v.getOperationalStatus())).toList();
        LinkedHashSet<String> invitees=new LinkedHashSet<>();
        List<String> vehicleIds=new ArrayList<>();
        Set<String> eligibleVehicleIds=new HashSet<>();
        for (Vehicle v:eligibleVehicles) {
            vehicleIds.add(v.getId());
            eligibleVehicleIds.add(v.getId());
            if (v.getOwnerId()!=null && !v.getOwnerId().isBlank()) invitees.add(v.getOwnerId());
            if (v.getManagingAgentId()!=null && !v.getManagingAgentId().isBlank()) invitees.add(v.getManagingAgentId());
            if (v.getAssignedDriverId()!=null && !v.getAssignedDriverId().isBlank()) invitees.add(v.getAssignedDriverId());
        }
        // Include every travel agent with explicitly approved access to an eligible vehicle.
        authorizations.findAll().stream()
                .filter(a -> "APPROVED".equalsIgnoreCase(a.getStatus()))
                .filter(a -> a.getVehicleId()!=null && eligibleVehicleIds.contains(a.getVehicleId()))
                .map(a -> a.getAgentId()).filter(id -> id!=null && !id.isBlank()).forEach(invitees::add);
        Map<String,String> responses=new HashMap<>();
        List<String> approvedInvitees=users.findAll().stream()
                .filter(u -> invitees.contains(u.getId()) && "APPROVED".equals(u.getStatus()))
                .map(UserAccount::getId).toList();
        for (String id:approvedInvitees) responses.put(id,"PENDING");
        if (approvedInvitees.isEmpty()) return "redirect:/admin/rental-coupons?error=noProviders";

        RentalVoucher campaign=new RentalVoucher();
        campaign.setCode(normalized); campaign.setTitle(title.trim());
        campaign.setDescription(description==null?"":description.trim());
        campaign.setProviderId("ADMIN_CAMPAIGN"); campaign.setProviderRole("ADMIN");
        campaign.setAdminCampaign(true); campaign.setStatus("ACTIVE");
        campaign.setDiscountType(discountType); campaign.setDiscountValue(discountValue);
        campaign.setMinimumBookingAmount(minimumBookingAmount); campaign.setMaximumDiscountAmount(maximumDiscountAmount);
        campaign.setMaximumUses(maximumUses); campaign.setMaximumUsesPerCustomer(maximumUsesPerCustomer);
        campaign.setStartsAt(start); campaign.setExpiresAt(end); campaign.setVehicleIds(vehicleIds);
        campaign.setInvitedProviderIds(approvedInvitees); campaign.setProviderResponses(responses);
        vouchers.save(campaign);

        for (String providerId:approvedInvitees) {
            notifications.notifyUser(providerId,"Festive coupon participation requested",
                    "ASMJ Rides invited you to participate in "+campaign.getTitle()+" ("+campaign.getCode()+"). Accept or decline the offer.",
                    "/rentals/vouchers",campaign.getId(),"RENTAL_COUPON_INVITATION");
        }
        return "redirect:/admin/rental-coupons?created";
    }

    @PostMapping("/admin/rental-coupons/{id}/status")
    public String status(Authentication auth, @PathVariable String id, @RequestParam String status) {
        admin(auth);
        if (!List.of("ACTIVE","PAUSED","DISABLED").contains(status)) return "redirect:/admin/rental-coupons?error=status";
        RentalVoucher campaign=vouchers.findById(id).orElseThrow();
        if (!campaign.isAdminCampaign()) return "redirect:/admin/rental-coupons?error=campaign";
        campaign.setStatus(status); vouchers.save(campaign);
        return "redirect:/admin/rental-coupons?updated";
    }
}
