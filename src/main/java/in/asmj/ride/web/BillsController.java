package in.asmj.ride.web;

import in.asmj.ride.model.*;
import in.asmj.ride.repo.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.security.core.Authentication;
import java.util.*;
import java.util.stream.Collectors;

@Controller
public class BillsController {
    private final VehicleRepository vehicles;
    private final UserAccountRepository users;
    private final RentalBookingRepository rentals;
    private final RideBookingRepository rides;
    private final PaymentRecordRepository payments;

    public BillsController(VehicleRepository vehicles, UserAccountRepository users, RentalBookingRepository rentals,
            RideBookingRepository rides, PaymentRecordRepository payments) {
        this.vehicles=vehicles; this.users=users; this.rentals=rentals; this.rides=rides; this.payments=payments;
    }

    @GetMapping("/bills")
    public String bills(Authentication auth, Model model) {
        UserAccount user=users.findByEmailIgnoreCase(auth.getName()).orElseThrow();
        boolean admin=user.hasGrantedRole("ADMIN");
        List<RentalBooking> rentalRows=rentals.findAllByOrderByCreatedAtDesc().stream().filter(b -> admin
                || user.getId().equals(b.getCustomerId())
                || (user.hasGrantedRole("FLEET_OWNER") && user.getId().equals(b.getVehicleOwnerId()))
                || (user.hasGrantedRole("TRAVEL_AGENT") && (user.getId().equals(b.getManagingAgentId()) || user.getId().equals(b.getBookingAcceptedById())))
                || (user.hasGrantedRole("DRIVER") && user.getId().equals(b.getAssignedDriverId()))).toList();

        Set<String> fleetDriverIds= user.hasGrantedRole("FLEET_OWNER") ? users.findAll().stream()
                .filter(x -> user.getId().equals(x.getFleetOwnerId())).map(UserAccount::getId).collect(Collectors.toSet()) : Set.of();
        List<RideBooking> rideRows=rides.findAll().stream().filter(r -> admin
                || user.getId().equals(r.getCustomerId())
                || (user.hasGrantedRole("DRIVER") && (user.getId().equals(r.getAssignedDriverId()) || user.getId().equals(r.getReturnAssignedDriverId())))
                || (user.hasGrantedRole("FLEET_OWNER") && (fleetDriverIds.contains(r.getAssignedDriverId()) || fleetDriverIds.contains(r.getReturnAssignedDriverId()))))
                .sorted(Comparator.comparing(RideBooking::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder()))).toList();

        List<RideBillRow> rideBills=new ArrayList<>();
        for (RideBooking ride : rideRows) {
            PaymentRecord payment=payments.findByRideId(ride.getId()).orElse(null);
            String status=payment==null ? ("COMPLETED".equals(ride.getStatus()) ? "PAYMENT_NOT_SUBMITTED" : "NOT_DUE") : payment.getStatus();
            rideBills.add(new RideBillRow(ride,payment,status));
        }
        Map<String,Vehicle> rentalVehicles=new HashMap<>(); Map<String,UserAccount> rentalPeople=new HashMap<>();
        for(RentalBooking b:rentalRows){if(b.getVehicleId()!=null)vehicles.findById(b.getVehicleId()).ifPresent(v->rentalVehicles.put(b.getId(),v)); for(String id:List.of(b.getCustomerId()==null?"":b.getCustomerId(),b.getVehicleOwnerId()==null?"":b.getVehicleOwnerId(),b.getAssignedDriverId()==null?"":b.getAssignedDriverId()))if(!id.isBlank()&&!rentalPeople.containsKey(id))users.findById(id).ifPresent(u->rentalPeople.put(id,u));}
        model.addAttribute("rentalVehicles",rentalVehicles); model.addAttribute("rentalPeople",rentalPeople);
        model.addAttribute("rentalBills",rentalRows);
        model.addAttribute("rideBills",rideBills);
        model.addAttribute("role",user.getRole());
        model.addAttribute("isAdmin",admin);
        return "bills";
    }

    public static class RideBillRow {
        private final RideBooking ride; private final PaymentRecord payment; private final String paymentStatus;
        RideBillRow(RideBooking ride, PaymentRecord payment, String paymentStatus){this.ride=ride;this.payment=payment;this.paymentStatus=paymentStatus;}
        public RideBooking getRide(){return ride;} public PaymentRecord getPayment(){return payment;} public String getPaymentStatus(){return paymentStatus;}
        public boolean isInvoiceReady(){return "COMPLETED".equals(ride.getStatus()) && (!"ROUND_TRIP".equals(ride.getJourneyType()) || "COMPLETED".equals(ride.getReturnLegStatus()));}
    }
}
