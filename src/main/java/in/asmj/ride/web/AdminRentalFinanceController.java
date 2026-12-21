package in.asmj.ride.web;

import in.asmj.ride.model.AdminAuditLog;
import in.asmj.ride.model.RentalBooking;
import in.asmj.ride.model.RentalCommissionConfig;
import in.asmj.ride.model.UserAccount;
import in.asmj.ride.repo.AdminAuditLogRepository;
import in.asmj.ride.repo.RentalBookingRepository;
import in.asmj.ride.repo.RentalCommissionConfigRepository;
import in.asmj.ride.repo.UserAccountRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Controller
public class AdminRentalFinanceController {
    private final UserAccountRepository users;
    private final RentalBookingRepository bookings;
    private final RentalCommissionConfigRepository configs;
    private final AdminAuditLogRepository audit;

    public AdminRentalFinanceController(UserAccountRepository users, RentalBookingRepository bookings,
            RentalCommissionConfigRepository configs, AdminAuditLogRepository audit) {
        this.users=users; this.bookings=bookings; this.configs=configs; this.audit=audit;
    }

    @GetMapping("/admin/finance/rentals")
    public String dashboard(@RequestParam(required=false) String q, Model model) {
        List<RentalBooking> all=bookings.findAllByOrderByCreatedAtDesc();
        String query=q==null?"":q.trim().toLowerCase(Locale.ROOT);
        List<RentalBooking> filtered=all.stream().filter(b -> query.isBlank()
                || contains(b.getId(),query) || contains(b.getCustomerId(),query)
                || contains(b.getVehicleOwnerId(),query) || contains(b.getManagingAgentId(),query)
                || contains(b.getInvoiceNumber(),query)).toList();
        RentalCommissionConfig config=configs.findById("default").orElseGet(RentalCommissionConfig::new);
        model.addAttribute("config",config);
        model.addAttribute("bookings",filtered.stream().limit(250).toList());
        model.addAttribute("totalBookings",all.size());
        model.addAttribute("verifiedPayments",all.stream().filter(b -> "VERIFIED".equals(b.getPaymentStatus())).count());
        model.addAttribute("assessedCount",all.stream().filter(b -> !"NOT_ASSESSED".equals(b.getCommissionStatus())).count());
        model.addAttribute("pendingCommission",all.stream().filter(b -> "ASSESSED".equals(b.getCommissionStatus())).mapToDouble(RentalBooking::getCommissionAmount).sum());
        model.addAttribute("collectedCommission",all.stream().filter(b -> "COLLECTED".equals(b.getCommissionStatus())).mapToDouble(RentalBooking::getCommissionAmount).sum());
        model.addAttribute("q",q==null?"":q);
        return "admin-rental-finance";
    }

    @PostMapping("/admin/finance/rentals/config")
    public String saveConfig(Authentication auth, @RequestParam(defaultValue="false") boolean enabled,
            @RequestParam double percentage, @RequestParam(defaultValue="0") double fixedPerBooking) {
        if (!Double.isFinite(percentage) || percentage<0 || percentage>100 || !Double.isFinite(fixedPerBooking) || fixedPerBooking<0 || fixedPerBooking>100000)
            return "redirect:/admin/finance/rentals?error=config";
        UserAccount actor=actor(auth);
        RentalCommissionConfig c=configs.findById("default").orElseGet(RentalCommissionConfig::new);
        c.setId("default"); c.setEnabled(enabled); c.setPercentage(percentage); c.setFixedPerBooking(fixedPerBooking);
        c.setUpdatedAt(Instant.now()); c.setUpdatedBy(actor.getId()); configs.save(c);
        log(actor,"RENTAL_COMMISSION_CONFIG","RENTAL_COMMISSION_CONFIG","default","enabled="+enabled+", percentage="+percentage+", fixed="+fixedPerBooking);
        return "redirect:/admin/finance/rentals?updated=config";
    }

    @PostMapping("/admin/finance/rentals/{id}/assess")
    public String assess(Authentication auth,@PathVariable String id) {
        RentalBooking b=bookings.findById(id).orElseThrow();
        if (!"VERIFIED".equals(b.getPaymentStatus()) || !"COMPLETED".equals(b.getStatus())
                || !"NOT_ASSESSED".equals(b.getCommissionStatus()) || !Double.isFinite(b.getFinalAmount()) || b.getFinalAmount()<=0)
            return "redirect:/admin/finance/rentals?error=assessment";
        RentalCommissionConfig c=configs.findById("default").orElse(null);
        if(c==null || !c.isEnabled()) return "redirect:/admin/finance/rentals?error=disabled";
        double commission=Math.round((b.getFinalAmount()*c.getPercentage()/100.0+c.getFixedPerBooking())*100.0)/100.0;
        if(!Double.isFinite(commission) || commission<=0 || commission>b.getFinalAmount()) return "redirect:/admin/finance/rentals?error=amount";
        UserAccount actor=actor(auth);
        b.setCommissionRate(c.getPercentage()); b.setCommissionFixedAmount(c.getFixedPerBooking());
        b.setCommissionAmount(commission); b.setCommissionStatus("ASSESSED");
        b.setCommissionAssessedAt(Instant.now()); b.setCommissionAssessedById(actor.getId());
        b.setCommissionNote("Commission rate and fixed fee snapshotted at assessment.");
        bookings.save(b);
        log(actor,"RENTAL_COMMISSION_ASSESSED","RENTAL_BOOKING",id,"₹"+commission+" assessed against verified rental payment.");
        return "redirect:/admin/finance/rentals?updated=assessed";
    }

    @PostMapping("/admin/finance/rentals/{id}/collect")
    public String collect(Authentication auth,@PathVariable String id,@RequestParam String reference,@RequestParam(required=false) String note) {
        String clean=reference==null?"":reference.trim();
        if(!clean.matches("[A-Za-z0-9@._/-]{5,100}")) return "redirect:/admin/finance/rentals?error=reference";
        RentalBooking b=bookings.findById(id).orElseThrow();
        if(!"ASSESSED".equals(b.getCommissionStatus()) || b.getCommissionAmount()<=0) return "redirect:/admin/finance/rentals?error=collection";
        UserAccount actor=actor(auth);
        b.setCommissionStatus("COLLECTED"); b.setCommissionPaymentReference(clean); b.setCommissionCollectedAt(Instant.now());
        b.setCommissionCollectedById(actor.getId()); b.setCommissionNote(note==null?"":note.trim()); bookings.save(b);
        log(actor,"RENTAL_COMMISSION_COLLECTED","RENTAL_BOOKING",id,"₹"+b.getCommissionAmount()+"; reference="+clean);
        return "redirect:/admin/finance/rentals?updated=collected";
    }

    private UserAccount actor(Authentication auth) {
        if(auth==null) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN);
        UserAccount u=users.findByEmailIgnoreCase(auth.getName()).orElseThrow();
        if(!u.hasGrantedRole("ADMIN")) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.FORBIDDEN);
        return u;
    }
    private boolean contains(String value,String q){return value!=null&&value.toLowerCase(Locale.ROOT).contains(q);}
    private void log(UserAccount actor,String action,String type,String id,String details){
        AdminAuditLog e=new AdminAuditLog(); e.setActorId(actor.getId()); e.setActorEmail(actor.getEmail());
        e.setAction(action); e.setTargetType(type); e.setTargetId(id); e.setDetails(details); audit.save(e);
    }
}
