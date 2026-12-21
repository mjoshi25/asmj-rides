package in.asmj.ride.web;

import in.asmj.ride.model.*;
import in.asmj.ride.repo.*;
import in.asmj.ride.service.DocumentRequirementService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;
import java.time.Instant;
import java.util.*;

@Controller
public class AdminManagementController {
    private static final Set<String> USER_STATUSES = Set.of("APPROVED", "PENDING", "REJECTED", "SUSPENDED");
    private static final Set<String> VEHICLE_STATUSES = Set.of("APPROVED", "PENDING", "REJECTED", "SUSPENDED");
    private static final Set<String> OPERATIONAL_STATUSES = Set.of("ACTIVE", "MAINTENANCE", "BLOCKED");
    private static final Set<String> RENTAL_STATUSES = Set.of("REQUESTED", "ACCEPTED", "DRIVER_ASSIGNED", "DRIVER_DECLINED", "DRIVER_ACCEPTED", "IN_PROGRESS", "COMPLETED_PENDING_PAYMENT", "COMPLETED", "CANCELLED");
    private static final Set<String> MANAGED_ROLES = Set.of("CUSTOMER", "DRIVER", "FLEET_OWNER", "TRAVEL_AGENT");

    private final UserAccountRepository users;
    private final VehicleRepository vehicles;
    private final RentalBookingRepository rentals;
    private final RideBookingRepository rides;
    private final AdminAuditLogRepository audit;
    private final TravelAgentProfileRepository agentProfiles;
    private final DocumentRequirementService documents;

    public AdminManagementController(UserAccountRepository users, VehicleRepository vehicles,
            RentalBookingRepository rentals, RideBookingRepository rides, AdminAuditLogRepository audit,
            TravelAgentProfileRepository agentProfiles, DocumentRequirementService documents) {
        this.users=users; this.vehicles=vehicles; this.rentals=rentals; this.rides=rides; this.audit=audit; this.agentProfiles=agentProfiles; this.documents=documents;
    }

    @GetMapping("/admin/management")
    public String management(@RequestParam(required=false) String q, @RequestParam(required=false) String role,
                             @RequestParam(required=false) String status, Model model) {
        List<UserAccount> allUsers=users.findAll();
        String query=q==null?"":q.trim().toLowerCase(Locale.ROOT);
        List<UserAccount> filtered=allUsers.stream()
            .filter(u -> query.isBlank() || contains(u.getName(),query) || contains(u.getEmail(),query) || contains(u.getMobile(),query) || Objects.equals(u.getId(),q))
            .filter(u -> role==null || role.isBlank() || u.hasRole(role))
            .filter(u -> status==null || status.isBlank() || status.equals(u.getStatus()))
            .sorted(Comparator.comparing(UserAccount::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
            .toList();
        List<Vehicle> allVehicles=vehicles.findAll();
        List<RentalBooking> allRentals=rentals.findAllByOrderByCreatedAtDesc();
        Map<String,UserAccount> ownerByVehicle=new HashMap<>();
        for(Vehicle vehicle:allVehicles) if(vehicle.getOwnerId()!=null) users.findById(vehicle.getOwnerId()).ifPresent(owner->ownerByVehicle.put(vehicle.getId(),owner));
        model.addAttribute("users",filtered); model.addAttribute("vehicles",allVehicles); model.addAttribute("vehicleOwners",ownerByVehicle);
        model.addAttribute("driverAccounts",allUsers.stream().filter(u -> u.hasGrantedRole("DRIVER") && "APPROVED".equals(u.getStatus()) && u.isMobileVerified()).toList());
        model.addAttribute("rentals",allRentals.stream().limit(100).toList());
        model.addAttribute("auditLogs",audit.findTop100ByOrderByCreatedAtDesc());
        model.addAttribute("totalUsers",allUsers.size());
        model.addAttribute("customers",allUsers.stream().filter(u->u.hasRole("CUSTOMER")).count());
        model.addAttribute("owners",allUsers.stream().filter(u->u.hasRole("FLEET_OWNER")).count());
        model.addAttribute("agents",allUsers.stream().filter(u->u.hasRole("TRAVEL_AGENT")).count());
        model.addAttribute("drivers",allUsers.stream().filter(u->u.hasRole("DRIVER")).count());
        model.addAttribute("vehicleCount",allVehicles.size()); model.addAttribute("rentalCount",allRentals.size());
        model.addAttribute("q",q==null?"":q); model.addAttribute("role",role==null?"":role); model.addAttribute("status",status==null?"":status);
        return "admin-management";
    }

    @GetMapping("/admin/accounts/{id}")
    public String accountDetails(@PathVariable String id, Model model) {
        UserAccount account=users.findById(id).orElseThrow();
        Map<String,Vehicle> linkedVehicles=new LinkedHashMap<>();
        vehicles.findByOwnerId(id).forEach(v -> linkedVehicles.put(v.getId(),v));
        vehicles.findByManagingAgentId(id).forEach(v -> linkedVehicles.put(v.getId(),v));
        List<Vehicle> owned=new ArrayList<>(linkedVehicles.values());
        List<RentalBooking> rentalHistory=rentals.findAll().stream().filter(b -> id.equals(b.getCustomerId()) || id.equals(b.getVehicleOwnerId()) || id.equals(b.getManagingAgentId()) || id.equals(b.getAssignedDriverId())).sorted(Comparator.comparing(RentalBooking::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder()))).toList();
        List<RideBooking> rideHistory=rides.findAll().stream().filter(r -> id.equals(r.getCustomerId()) || id.equals(r.getAssignedDriverId()) || id.equals(r.getReturnAssignedDriverId())).toList();
        List<UserAccount> assignedDrivers=users.findAll().stream().filter(u -> id.equals(u.getFleetOwnerId())).toList();
        model.addAttribute("account",account); model.addAttribute("ownedVehicles",owned);
        model.addAttribute("rentalHistory",rentalHistory); model.addAttribute("rideHistory",rideHistory);
        model.addAttribute("assignedDrivers",assignedDrivers); model.addAttribute("agentProfile",agentProfiles.findByUserId(id).orElse(null));
        model.addAttribute("auditLogs",audit.findTop50ByTargetIdOrderByCreatedAtDesc(id));
        model.addAttribute("availableRoles",MANAGED_ROLES);
        model.addAttribute("fleetOwners",users.findByRoleIn(List.of("FLEET_OWNER")).stream().filter(u -> "APPROVED".equals(u.getStatus())).toList());
        return "admin-account-detail";
    }

    @PostMapping("/admin/accounts/{id}/status")
    public String updateAccountStatus(@PathVariable String id, @RequestParam String status, Authentication auth) {
        if(!USER_STATUSES.contains(status)) return "redirect:/admin/management?error=status";
        UserAccount u=users.findById(id).orElseThrow();
        if(u.hasGrantedRole("ADMIN")) return "redirect:/admin/accounts/"+id+"?error=protected";
        if("APPROVED".equals(status) && !documents.verifiedUserDocuments(u)) return "redirect:/admin/accounts/"+id+"?error=documents";
        String previous=u.getStatus(); u.setStatus(status); if("SUSPENDED".equals(status)) u.setAvailable(false);
        users.save(u); log(auth,"ACCOUNT_STATUS", "USER",id,previous+" -> "+status);
        return "redirect:/admin/accounts/"+id+"?updated=status";
    }

    @PostMapping("/admin/accounts/{id}/roles")
    public String updateRole(@PathVariable String id,@RequestParam String role,@RequestParam String action,Authentication auth) {
        String normalized="VEHICLE_OWNER".equalsIgnoreCase(role)?"FLEET_OWNER":role.toUpperCase(Locale.ROOT);
        if(!MANAGED_ROLES.contains(normalized) || !Set.of("GRANT","REVOKE").contains(action)) return "redirect:/admin/accounts/"+id+"?error=role";
        UserAccount u=users.findById(id).orElseThrow();
        if(u.hasGrantedRole("ADMIN") || normalized.equals("ADMIN")) return "redirect:/admin/accounts/"+id+"?error=protected";
        if("GRANT".equals(action)) u.grantRole(normalized); else u.revokeRole(normalized);
        users.save(u); log(auth,"ROLE_"+action,"USER",id,normalized);
        return "redirect:/admin/accounts/"+id+"?updated=role";
    }

    @PostMapping("/admin/accounts/{id}/driver-availability")
    public String updateDriverAvailability(@PathVariable String id,@RequestParam boolean available,Authentication auth) {
        UserAccount driver=users.findById(id).orElseThrow();
        if(!driver.hasRole("DRIVER")) return "redirect:/admin/accounts/"+id+"?error=driver";
        driver.setAvailable(available); users.save(driver);
        log(auth,"DRIVER_AVAILABILITY","USER",id,Boolean.toString(available));
        return "redirect:/admin/accounts/"+id+"?updated=driver";
    }

    @PostMapping("/admin/accounts/{id}/fleet-association")
    public String updateDriverFleet(@PathVariable String id,@RequestParam(required=false) String fleetOwnerId,Authentication auth) {
        UserAccount driver=users.findById(id).orElseThrow();
        if(!driver.hasRole("DRIVER")) return "redirect:/admin/accounts/"+id+"?error=driver";
        if(fleetOwnerId==null || fleetOwnerId.isBlank()) {
            String previous=driver.getFleetOwnerId(); driver.setFleetOwnerId(null); driver.setPendingFleetOwnerId(null); driver.setFleetAssociationStatus("UNASSIGNED");
            users.save(driver); log(auth,"DRIVER_FLEET_UNASSIGNED","USER",id,"Previous fleet owner: "+previous);
            return "redirect:/admin/accounts/"+id+"?updated=fleet";
        }
        UserAccount owner=users.findById(fleetOwnerId).orElse(null);
        if(owner==null || !owner.hasGrantedRole("FLEET_OWNER") || !"APPROVED".equals(owner.getStatus())) return "redirect:/admin/accounts/"+id+"?error=fleet";
        String previous=driver.getFleetOwnerId(); driver.setFleetOwnerId(owner.getId()); driver.setPendingFleetOwnerId(null); driver.setFleetAssociationStatus("APPROVED");
        users.save(driver); log(auth,"DRIVER_FLEET_ASSIGNED","USER",id,"Fleet owner "+previous+" -> "+owner.getId());
        return "redirect:/admin/accounts/"+id+"?updated=fleet";
    }

    @PostMapping("/admin/vehicles/{id}/driver")
    public String assignVehicleDriver(@PathVariable String id,@RequestParam(required=false) String driverId,Authentication auth) {
        Vehicle vehicle=vehicles.findById(id).orElseThrow();
        if(driverId==null || driverId.isBlank()) {
            String previous=vehicle.getAssignedDriverId(); vehicle.setAssignedDriverId(null); vehicles.save(vehicle);
            log(auth,"VEHICLE_DRIVER_UNASSIGNED","VEHICLE",id,"Previous driver: "+previous);
            return "redirect:/admin/management?updated=vehicleDriver";
        }
        UserAccount driver=users.findById(driverId).orElse(null);
        if(driver==null || !driver.hasGrantedRole("DRIVER") || !"APPROVED".equals(driver.getStatus()) || !driver.isMobileVerified() || (driver.getFleetOwnerId()!=null && !driver.getFleetOwnerId().equals(vehicle.getOwnerId()))) return "redirect:/admin/management?error=driverAssignment";
        String previous=vehicle.getAssignedDriverId(); vehicle.setAssignedDriverId(driver.getId()); vehicles.save(vehicle);
        log(auth,"VEHICLE_DRIVER_ASSIGNED","VEHICLE",id,"Driver "+previous+" -> "+driver.getId());
        return "redirect:/admin/management?updated=vehicleDriver";
    }

    @PostMapping("/admin/vehicles/{id}/status")
    public String updateVehicleStatus(@PathVariable String id,@RequestParam String status,Authentication auth) {
        if(!VEHICLE_STATUSES.contains(status)) return "redirect:/admin/management?error=vehicle";
        Vehicle v=vehicles.findById(id).orElseThrow();
        if("APPROVED".equals(status) && !documents.verifiedVehicleDocuments(v)) return "redirect:/admin/management?error=vehicleDocuments";
        String previous=v.getStatus(); v.setStatus(status); vehicles.save(v);
        log(auth,"VEHICLE_APPROVAL_STATUS","VEHICLE",id,previous+" -> "+status);
        return "redirect:/admin/management?updated=vehicle";
    }

    @PostMapping("/admin/vehicles/{id}/operational-status")
    public String updateVehicleOperationalStatus(@PathVariable String id,@RequestParam String status,Authentication auth) {
        if(!OPERATIONAL_STATUSES.contains(status)) return "redirect:/admin/management?error=vehicle";
        Vehicle v=vehicles.findById(id).orElseThrow(); String previous=v.getOperationalStatus(); v.setOperationalStatus(status); vehicles.save(v);
        log(auth,"VEHICLE_OPERATIONAL_STATUS","VEHICLE",id,previous+" -> "+status);
        return "redirect:/admin/management?updated=vehicle";
    }

    @PostMapping("/admin/rentals/{id}/status")
    public String updateRentalStatus(@PathVariable String id,@RequestParam String status,Authentication auth) {
        if(!RENTAL_STATUSES.contains(status)) return "redirect:/admin/management?error=rental";
        RentalBooking b=rentals.findById(id).orElseThrow(); String previous=b.getStatus();
        if("COMPLETED".equals(status) && !"VERIFIED".equals(b.getPaymentStatus())) return "redirect:/admin/management?error=paymentRequired";
        if("CANCELLED".equals(status) && "VERIFIED".equals(b.getPaymentStatus())) return "redirect:/admin/management?error=refundRequired";
        b.setStatus(status); b.setUpdatedAt(Instant.now()); rentals.save(b);
        log(auth,"RENTAL_STATUS_OVERRIDE","RENTAL_BOOKING",id,previous+" -> "+status);
        return "redirect:/admin/management?updated=rental";
    }

    private boolean contains(String value,String query){return value!=null&&value.toLowerCase(Locale.ROOT).contains(query);}
    private void log(Authentication auth,String action,String type,String id,String details){
        AdminAuditLog entry=new AdminAuditLog();
        UserAccount actor=users.findByEmailIgnoreCase(auth.getName()).orElse(null);
        entry.setActorId(actor==null?null:actor.getId()); entry.setActorEmail(auth.getName());
        entry.setAction(action); entry.setTargetType(type); entry.setTargetId(id); entry.setDetails(details); audit.save(entry);
    }
}
