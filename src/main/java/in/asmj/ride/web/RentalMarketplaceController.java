package in.asmj.ride.web;

import in.asmj.ride.model.*;
import in.asmj.ride.repo.*;
import in.asmj.ride.service.RideNotificationService;
import in.asmj.ride.service.AgentVehicleAuthorizationService;
import in.asmj.ride.service.VehicleReservationLockService;
import in.asmj.ride.service.GoogleRoutesService;
import in.asmj.ride.service.RentalFareService;
import in.asmj.ride.service.CloudinaryUploadService;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.stereotype.Controller;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.Authentication;
import jakarta.servlet.http.HttpSession;
import java.time.*;import java.util.*;

@Controller
public class RentalMarketplaceController {
 @Value("${google.maps.browser-key:}") private String googleMapsBrowserKey;
 private final org.springframework.data.mongodb.core.MongoTemplate mongo; private final RentalBookingRepository bookings; private final VehicleRepository vehicles; private final UserAccountRepository users; private final RideNotificationService notifications; private final RentalReviewRepository reviews; private final AgentVehicleAuthorizationRepository authorizations; private final AgentVehicleAuthorizationService authorizationService; private final ServiceCityRepository cities; private final VehicleReservationLockService reservationLocks; private final RentalVoucherRepository vouchers; private final GoogleRoutesService googleRoutes; private final RentalFareService rentalFares; private final CloudinaryUploadService uploads;
 public RentalMarketplaceController(RentalBookingRepository b,VehicleRepository v,UserAccountRepository u,RideNotificationService n,RentalReviewRepository r,AgentVehicleAuthorizationRepository ar,AgentVehicleAuthorizationService as,ServiceCityRepository c,VehicleReservationLockService locks,RentalVoucherRepository vr,GoogleRoutesService gr,RentalFareService rf,CloudinaryUploadService up,org.springframework.data.mongodb.core.MongoTemplate mongo){this.mongo=mongo;bookings=b;vehicles=v;users=u;notifications=n;reviews=r;authorizations=ar;authorizationService=as;cities=c;reservationLocks=locks;vouchers=vr;googleRoutes=gr;rentalFares=rf;uploads=up;}
 private LocalDateTime indiaNow(){return LocalDateTime.now(ZoneId.of("Asia/Kolkata"));}
 private UserAccount me(Authentication a){return users.findByEmailIgnoreCase(a.getName()).orElseThrow();}
 private UserAccount authenticatedCustomer(Authentication a){
  if(a==null||!a.isAuthenticated()||"anonymousUser".equals(a.getPrincipal()))return null;
  UserAccount u=users.findByEmailIgnoreCase(a.getName()).orElse(null);
  return u!=null&&u.hasGrantedRole("CUSTOMER")?u:null;
 }
 private boolean providerOwns(UserAccount u,Vehicle v){return v.getOwnerId()!=null&&v.getOwnerId().equals(u.getId());}
 private boolean manages(UserAccount u,Vehicle v,String permission){return providerOwns(u,v)||(u.hasGrantedRole("TRAVEL_AGENT")&&authorizationService.canManage(u.getId(),v.getId(),permission));}
 private boolean route(Vehicle v,String from,String to,String journey){return supportsJourney(v,journey);}
 private boolean supportsJourney(Vehicle v,String journey){return "ROUND_TRIP".equals(journey)?v.isSupportsRoundTrip():v.isSupportsOneWay();}
 private boolean overlaps(Vehicle v,LocalDateTime start,LocalDateTime end){return bookings.findByVehicleIdAndStatusIn(v.getId(),List.of("REQUESTED","ACCEPTED","DRIVER_ASSIGNED","DRIVER_DECLINED","DRIVER_ACCEPTED","IN_PROGRESS","COMPLETED_PENDING_PAYMENT")).stream().anyMatch(b->b.getPickupAt()!=null&&b.getReturnAt()!=null&&start.isBefore(b.getReturnAt())&&end.isAfter(b.getPickupAt()));}

 private boolean voucherEligible(RentalVoucher x,Vehicle v,UserAccount customer){
  Instant now=Instant.now();
  if(x==null||customer==null||!"ACTIVE".equals(x.getStatus())||x.getStartsAt()==null||x.getExpiresAt()==null
      ||now.isBefore(x.getStartsAt())||now.isAfter(x.getExpiresAt())||x.getRedeemedCount()>=x.getMaximumUses())return false;
  if(!x.isAdminCampaign()&&!x.getVehicleIds().isEmpty()&&!x.getVehicleIds().contains(v.getId()))return false;
  if(x.isAdminCampaign()){
   if(!acceptedProviderForVehicle(x,v))return false;
  }else if(!Objects.equals(x.getProviderId(),v.getOwnerId())&&!Objects.equals(x.getProviderId(),v.getManagingAgentId()))return false;
  return customerVoucherRedemptions(x,customer.getId(),null)<x.getMaximumUsesPerCustomer();
 }
 private long customerVoucherRedemptions(RentalVoucher voucher,String customerId,String excludeBookingId){
  if(voucher==null||customerId==null)return 0;
  // A coupon is consumed only after the provider confirms the quote and a real
  // discount is applied. Pending, cancelled or rejected requests must not use
  // up a customer's per-coupon allowance.
  return bookings.findByVoucherIdAndCustomerId(voucher.getId(),customerId).stream()
      .filter(existing->!Objects.equals(existing.getId(),excludeBookingId))
      .filter(existing->existing.getDiscountAmount()>0.009)
      .count();
 }
 private boolean voucherEligibleForExistingBooking(RentalVoucher x,Vehicle v,UserAccount customer,String bookingId){
  if(!voucherEligibleBaseAndProvider(x,v))return false;
  if(customer==null)return false;
  long prior=customerVoucherRedemptions(x,customer.getId(),bookingId);
  return prior<x.getMaximumUsesPerCustomer();
 }
 private boolean voucherEligibleBaseAndProvider(RentalVoucher x,Vehicle v){
  Instant now=Instant.now();
  if(x==null||!"ACTIVE".equals(x.getStatus())||x.getStartsAt()==null||x.getExpiresAt()==null
      ||now.isBefore(x.getStartsAt())||now.isAfter(x.getExpiresAt())||x.getRedeemedCount()>=x.getMaximumUses())return false;
  if(!x.isAdminCampaign()&&!x.getVehicleIds().isEmpty()&&!x.getVehicleIds().contains(v.getId()))return false;
  if(x.isAdminCampaign())return acceptedProviderForVehicle(x,v);
  return Objects.equals(x.getProviderId(),v.getOwnerId())||Objects.equals(x.getProviderId(),v.getManagingAgentId());
 }
 private double discount(RentalVoucher x,double amount){if(amount<x.getMinimumBookingAmount())return 0;double d="PERCENT".equals(x.getDiscountType())?amount*x.getDiscountValue()/100.0:x.getDiscountValue();if(x.getMaximumDiscountAmount()>0)d=Math.min(d,x.getMaximumDiscountAmount());return Math.max(0,Math.min(amount,d));}
 @GetMapping("/rentals/vouchers") public String voucherPage(Authentication a,Model m){
  UserAccount u=me(a);
  if(!u.hasGrantedRole("FLEET_OWNER")&&!u.hasGrantedRole("TRAVEL_AGENT")&&!u.hasGrantedRole("DRIVER"))return "access-denied";
  m.addAttribute("vouchers",u.hasGrantedRole("DRIVER")?List.of():vouchers.findByProviderIdOrderByCreatedAtDesc(u.getId()));
  m.addAttribute("vehicles",vehicles.findAll().stream().filter(v->manages(u,v,"MANAGE_LISTING")).toList());
  m.addAttribute("currentProviderId",u.getId());
  List<RentalVoucher> invitedCampaigns=vouchers.findAll().stream().filter(RentalVoucher::isAdminCampaign)
      .filter(x->x.getInvitedProviderIds().contains(u.getId()))
      .sorted(Comparator.comparing(RentalVoucher::getCreatedAt,Comparator.nullsLast(Comparator.reverseOrder())))
      .toList();
  // Older campaign records may contain the invitee ID but lack an initialized response entry.
  // Treat that state as PENDING so the recipient can still accept or decline.
  Map<String,String> campaignResponseStatuses=new HashMap<>();
  for(RentalVoucher campaign:invitedCampaigns){
   Map<String,String> responseMap=new HashMap<>(campaign.getProviderResponses());
   String savedResponse=responseMap.get(u.getId());
   if(savedResponse==null||savedResponse.isBlank()){
    savedResponse="PENDING";
    responseMap.put(u.getId(),savedResponse);
    campaign.setProviderResponses(responseMap);
    // Persist legacy invitations that predate per-recipient response initialization.
    vouchers.save(campaign);
   }
   campaignResponseStatuses.put(campaign.getId(),savedResponse);
  }
  m.addAttribute("campaignResponseStatuses",campaignResponseStatuses);
  m.addAttribute("adminCoupons",invitedCampaigns);
  return "rental-vouchers";
 }
 @PostMapping("/rentals/vouchers/{id}/respond") public String respondAdminCoupon(Authentication a,@PathVariable String id,@RequestParam String response){
  UserAccount u=me(a);
  if(!u.hasGrantedRole("FLEET_OWNER")&&!u.hasGrantedRole("TRAVEL_AGENT")&&!u.hasGrantedRole("DRIVER"))return "access-denied";
  String decision=response==null?"":response.trim().toUpperCase(Locale.ROOT);
  if(!List.of("ACCEPT","DECLINE").contains(decision))return "redirect:/rentals/vouchers?error=response";
  RentalVoucher campaign=vouchers.findById(id).orElse(null);
  if(campaign==null||!campaign.isAdminCampaign()||campaign.getInvitedProviderIds()==null||!campaign.getInvitedProviderIds().contains(u.getId())
      ||!"ACTIVE".equals(campaign.getStatus())||campaign.getExpiresAt()==null||Instant.now().isAfter(campaign.getExpiresAt()))
    return "redirect:/rentals/vouchers?error=invitation";
  Map<String,String> responses=new HashMap<>();
  if(campaign.getProviderResponses()!=null)responses.putAll(campaign.getProviderResponses());
  String savedDecision="ACCEPT".equals(decision)?"ACCEPTED":"DECLINED";
  responses.put(u.getId(),savedDecision);
  campaign.setProviderResponses(responses);
  RentalVoucher savedCampaign=vouchers.save(campaign);
  String persistedDecision=savedCampaign.getProviderResponse(u.getId());
  if(!savedDecision.equals(persistedDecision)){
   return "redirect:/rentals/vouchers?error=response";
  }
  String actionLabel="ACCEPTED".equals(savedDecision)?"accepted":"declined";
  notifications.notifyAdmins("Festive coupon invitation "+actionLabel,
      u.getName()+" ("+u.getEmail()+") has "+actionLabel+" campaign "+campaign.getCode()+".",
      "/admin/rental-coupons",campaign.getId(),"RENTAL_COUPON_RESPONSE");
  return "redirect:/rentals/vouchers?coupon"+("ACCEPTED".equals(savedDecision)?"Accepted":"Declined");
 }
 @PostMapping("/rentals/vouchers/create") public String createVoucher(Authentication a,@RequestParam String code,@RequestParam String title,@RequestParam String discountType,@RequestParam double discountValue,@RequestParam(defaultValue="0") double minimumBookingAmount,@RequestParam(defaultValue="0") double maximumDiscountAmount,@RequestParam(defaultValue="100") int maximumUses,@RequestParam(defaultValue="1") int maximumUsesPerCustomer,@RequestParam String startsAt,@RequestParam String expiresAt,@RequestParam(required=false) List<String> vehicleIds){UserAccount u=me(a);if(!u.hasGrantedRole("FLEET_OWNER")&&!u.hasGrantedRole("TRAVEL_AGENT"))return "access-denied";String normalized=code.trim().toUpperCase(Locale.ROOT);if(!normalized.matches("[A-Z0-9_-]{4,20}")||vouchers.findByCodeIgnoreCase(normalized).isPresent()||!List.of("PERCENT","FIXED").contains(discountType)||!Double.isFinite(discountValue)||discountValue<=0||("PERCENT".equals(discountType)&&discountValue>100)||minimumBookingAmount<0||maximumDiscountAmount<0||maximumUses<1||maximumUsesPerCustomer<1)return "redirect:/rentals/vouchers?error=validation";List<String> scoped=new ArrayList<>();if(vehicleIds!=null)for(String vid:vehicleIds){Vehicle v=vehicles.findById(vid).orElse(null);if(v==null||!manages(u,v,"MANAGE_LISTING"))return "redirect:/rentals/vouchers?error=vehicle";scoped.add(vid);}Instant start=LocalDateTime.parse(startsAt).atZone(ZoneId.systemDefault()).toInstant(),end=LocalDateTime.parse(expiresAt).atZone(ZoneId.systemDefault()).toInstant();if(!end.isAfter(start))return "redirect:/rentals/vouchers?error=dates";RentalVoucher x=new RentalVoucher();x.setCode(normalized);x.setTitle(title.trim());x.setProviderId(u.getId());x.setProviderRole(u.hasGrantedRole("TRAVEL_AGENT")?"TRAVEL_AGENT":"FLEET_OWNER");x.setDiscountType(discountType);x.setDiscountValue(discountValue);x.setMinimumBookingAmount(minimumBookingAmount);x.setMaximumDiscountAmount(maximumDiscountAmount);x.setMaximumUses(maximumUses);x.setMaximumUsesPerCustomer(maximumUsesPerCustomer);x.setStartsAt(start);x.setExpiresAt(end);x.setVehicleIds(scoped);vouchers.save(x);for(UserAccount c:users.findByRoleIn(List.of("CUSTOMER")))if("APPROVED".equals(c.getStatus()))notifications.notifyUser(c.getId(),"New rental voucher: "+normalized,title+" — "+( "PERCENT".equals(discountType)?discountValue+"% off":"₹"+discountValue+" off")+". Check eligibility and expiry before booking.","/rentals/search",x.getId(),"RENTAL_VOUCHER");return "redirect:/rentals/vouchers?created";}
 @PostMapping("/rentals/vouchers/{id}/disable") public String disableVoucher(Authentication a,@PathVariable String id){UserAccount u=me(a);RentalVoucher x=vouchers.findById(id).orElseThrow();if(!u.getId().equals(x.getProviderId()))return "access-denied";x.setStatus("DISABLED");vouchers.save(x);return "redirect:/rentals/vouchers?disabled";}
 private String supportedKey(Vehicle v,String cityId,boolean pickup){ServiceCity city=cities.findById(cityId).filter(ServiceCity::isActive).orElse(null);if(city==null||city.getPinCodes()==null||city.getPinCodes().isEmpty())return null;return city.getId()+"::"+city.getPinCodes().get(0);}
 private void addRouteKeyMaps(Model m,List<Vehicle> found,String pickupKey,String dropKey){Map<String,String> p=new HashMap<>(),d=new HashMap<>();for(Vehicle v:found){p.put(v.getId(),pickupKey);d.put(v.getId(),dropKey);}m.addAttribute("pickupKeys",p);m.addAttribute("dropKeys",d);}
 private void addAvailableCoupons(Model m,List<Vehicle> found,UserAccount customer){
  Instant now=Instant.now();
  List<RentalVoucher> active=vouchers.findAll().stream()
      .filter(x->"ACTIVE".equals(x.getStatus())&&x.getStartsAt()!=null&&x.getExpiresAt()!=null
          &&!now.isBefore(x.getStartsAt())&&!now.isAfter(x.getExpiresAt())&&x.getRedeemedCount()<x.getMaximumUses())
      .filter(x->customer==null||customerVoucherRedemptions(x,customer.getId(),null)<x.getMaximumUsesPerCustomer())
      .filter(x->found.stream().anyMatch(v->couponAcceptedForVehicle(x,v)))
      .toList();
  Map<String,List<RentalVoucher>> byVehicle=new HashMap<>();
  for(Vehicle v:found)byVehicle.put(v.getId(),active.stream().filter(x->couponAcceptedForVehicle(x,v)).toList());
  m.addAttribute("availableVouchers",active);
  m.addAttribute("vehicleCoupons",byVehicle);
 }
 private boolean couponAcceptedForVehicle(RentalVoucher x,Vehicle v){
  if(!x.isAdminCampaign()&&!x.getVehicleIds().isEmpty()&&!x.getVehicleIds().contains(v.getId()))return false;
  if(x.isAdminCampaign())return acceptedProviderForVehicle(x,v);
  return Objects.equals(x.getProviderId(),v.getOwnerId())||Objects.equals(x.getProviderId(),v.getManagingAgentId());
 }
 /** An accepted campaign response by an associated owner, managing agent, assigned driver,
  * or explicitly approved travel agent for this vehicle makes it eligible. */
 private boolean acceptedProviderForVehicle(RentalVoucher campaign,Vehicle vehicle){
  Set<String> associatedIds=new HashSet<>();
  if(vehicle.getOwnerId()!=null&&!vehicle.getOwnerId().isBlank())associatedIds.add(vehicle.getOwnerId());
  if(vehicle.getManagingAgentId()!=null&&!vehicle.getManagingAgentId().isBlank())associatedIds.add(vehicle.getManagingAgentId());
  if(vehicle.getAssignedDriverId()!=null&&!vehicle.getAssignedDriverId().isBlank())associatedIds.add(vehicle.getAssignedDriverId());
  if(vehicle.getOwnerId()!=null&&!vehicle.getOwnerId().isBlank()){
   authorizations.findByOwnerIdAndStatus(vehicle.getOwnerId(),"APPROVED").stream()
       .filter(a->vehicle.getId().equals(a.getVehicleId()))
       .map(AgentVehicleAuthorization::getAgentId).filter(Objects::nonNull).forEach(associatedIds::add);
  }
  // The response itself is the durable consent record. Do not require the old
  // invitation snapshot to still contain the provider: legacy campaigns and
  // changed vehicle associations can make that snapshot stale after acceptance.
  return associatedIds.stream().anyMatch(id->hasAcceptedCampaignResponse(campaign,id));
 }
 private boolean hasAcceptedCampaignResponse(RentalVoucher campaign,String providerId){
  if(campaign==null||providerId==null||providerId.isBlank())return false;
  if("ACCEPTED".equalsIgnoreCase(Objects.toString(campaign.getProviderResponse(providerId),"")))return true;
  // Support legacy response maps whose key was saved as the provider email.
  UserAccount provider=users.findById(providerId).orElse(null);
  if(provider==null||provider.getEmail()==null||campaign.getProviderResponses()==null)return false;
  return campaign.getProviderResponses().entrySet().stream().anyMatch(e->
      e.getKey()!=null&&e.getKey().equalsIgnoreCase(provider.getEmail())
      &&"ACCEPTED".equalsIgnoreCase(Objects.toString(e.getValue(),"")));
 }
 private void addRentalEstimate(Model m,String pickupKey,String dropKey,String journey){try{String fromId=pickupKey.split("::",2)[0],toId=dropKey.split("::",2)[0];ServiceCity from=cities.findById(fromId).orElse(null),to=cities.findById(toId).orElse(null);if(from==null||to==null)return;var estimate=googleRoutes.estimate(from.getCity()+", "+from.getState()+", India",to.getCity()+", "+to.getState()+", India");if(estimate.isPresent()){boolean roundTrip="ROUND_TRIP".equals(journey);double multiplier=roundTrip?2.0:1.0;double oneWayKm=estimate.get().distanceKm();double km=oneWayKm*multiplier;double includedKm=rentalFares.includedKm();double baseFare=rentalFares.baseFare();double distanceCharge=Math.max(0,km-includedKm)*rentalFares.ratePerKm();double calculated=baseFare+distanceCharge;double total=rentalFares.estimate(km);double minimumAdjustment=Math.max(0,total-calculated);m.addAttribute("estimatedDistanceKm",km);m.addAttribute("estimatedFare",total);m.addAttribute("rentalBaseFare",baseFare);m.addAttribute("rentalIncludedKm",includedKm);m.addAttribute("rentalDistanceCharge",distanceCharge);m.addAttribute("rentalMinimumAdjustment",minimumAdjustment);m.addAttribute("rentalPerKmRate",rentalFares.ratePerKm());m.addAttribute("routeDurationMinutes",estimate.get().durationMinutes()*multiplier);m.addAttribute("routeEstimateAvailable",true);}else m.addAttribute("routeEstimateAvailable",false);}catch(Exception ignored){m.addAttribute("routeEstimateAvailable",false);}}
 @PostMapping("/locations/resolve") @ResponseBody public Map<String,Object> resolveIndiaLocation(@RequestBody Map<String,String> payload){
  String city=payload.getOrDefault("city","").trim(),district=payload.getOrDefault("district","").trim(),state=payload.getOrDefault("state","").trim(),pin=payload.getOrDefault("pinCode","").trim();
  if(city.isBlank()||state.isBlank()||city.length()>100||district.length()>100||state.length()>100||(!pin.isBlank()&&!pin.matches("[1-9][0-9]{5}"))) throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST,"Invalid Indian location");
  ServiceCity record=cities.findAllByOrderByCityAsc().stream().filter(c->city.equalsIgnoreCase(c.getCity())&&state.equalsIgnoreCase(c.getState())&&(district.isBlank()||district.equalsIgnoreCase(c.getDistrict()))).findFirst().orElse(null);
  if(record==null){record=new ServiceCity();record.setCity(city);record.setDistrict(district.isBlank()?city:district);record.setState(state);record.setPinCodes(new ArrayList<>());}record.setActive(true);
  if(!pin.isBlank()&&!record.getPinCodes().contains(pin)){List<String> pins=new ArrayList<>(record.getPinCodes());pins.add(pin);record.setPinCodes(pins);}
  record.touch();record=cities.save(record);
  Map<String,Object> result=new LinkedHashMap<>();result.put("id",record.getId());result.put("city",record.getCity());result.put("state",record.getState());result.put("pinCode",pin);return result;
 }
 private String safeMapAddress(String value){if(value==null)return "";String cleaned=value.trim();return cleaned.length()>300?cleaned.substring(0,300):cleaned;}
 @PostMapping("/vehicles/search") public String publicCitySearch(@RequestParam String pickupCityId,@RequestParam String dropCityId,@RequestParam String pickupAt,@RequestParam String returnAt,@RequestParam(defaultValue="ONE_WAY") String journey,@RequestParam(defaultValue="WITH_DRIVER") String mode,@RequestParam(required=false) String pickupAddress,@RequestParam(required=false) String dropAddress,Model m,HttpSession session,Authentication authentication){
  // Keep the exact search context in the session so an anonymous customer can sign in
  // and return to the same available-vehicle results instead of starting over.
  session.setAttribute("asmjRentalSearchPickupCityId", pickupCityId);
  session.setAttribute("asmjRentalSearchDropCityId", dropCityId);
  session.setAttribute("asmjRentalSearchPickupAt", pickupAt);
  session.setAttribute("asmjRentalSearchReturnAt", returnAt);
  session.setAttribute("asmjRentalSearchJourney", journey);
  session.setAttribute("asmjRentalSearchMode", mode);
  session.setAttribute("asmjRentalSearchPickupAddress", safeMapAddress(pickupAddress));
  session.setAttribute("asmjRentalSearchDropAddress", safeMapAddress(dropAddress));
  ServiceCity from=cities.findById(pickupCityId).filter(ServiceCity::isActive).orElse(null),to=cities.findById(dropCityId).filter(ServiceCity::isActive).orElse(null);
  if(from==null||to==null||!List.of("ONE_WAY","ROUND_TRIP").contains(journey)||!List.of("WITH_DRIVER","SELF_DRIVE").contains(mode))return "redirect:/?error=locations";
  LocalDateTime start,end;try{start=LocalDateTime.parse(pickupAt);end=LocalDateTime.parse(returnAt);}catch(Exception ex){return "redirect:/?error=dates";}
  if(!end.isAfter(start)||start.isBefore(indiaNow()))return "redirect:/?error=dates";
  Map<String,String> pickupMap=new HashMap<>(),dropMap=new HashMap<>();List<Vehicle> found=new ArrayList<>();
  for(Vehicle v:vehicles.findByStatus("APPROVED")){if(!"ACTIVE".equals(v.getOperationalStatus())||("WITH_DRIVER".equals(mode)?!v.isSupportsWithDriver():!v.isSupportsSelfDrive())||!supportsJourney(v,journey)||overlaps(v,start,end))continue;String pk=from.getId()+"::",dk=to.getId()+"::";found.add(v);pickupMap.put(v.getId(),pk);dropMap.put(v.getId(),dk);}
  m.addAttribute("vehicles",found);m.addAttribute("pickupKeys",pickupMap);m.addAttribute("dropKeys",dropMap);m.addAttribute("pickupKey",from.getCity());m.addAttribute("dropKey",to.getCity());m.addAttribute("pickupAt",pickupAt);m.addAttribute("returnAt",returnAt);m.addAttribute("journey",journey);m.addAttribute("mode",mode);m.addAttribute("pickupAddress",safeMapAddress(pickupAddress));m.addAttribute("dropAddress",safeMapAddress(dropAddress));addAvailableCoupons(m,found,authenticatedCustomer(authentication));
  String estimatePickup=from.getId()+"::"+(from.getPinCodes().isEmpty()?"":from.getPinCodes().get(0));String estimateDrop=to.getId()+"::"+(to.getPinCodes().isEmpty()?"":to.getPinCodes().get(0));addRentalEstimate(m,estimatePickup,estimateDrop,journey);return "rental-results";
 }
 @GetMapping("/rentals/resume-search") public String resumeSearch(Authentication authentication, Model model, HttpSession session, @RequestParam(required=false) String vehicleId){
  if(authentication==null || !authentication.isAuthenticated() || !me(authentication).hasGrantedRole("CUSTOMER")) return "redirect:/login";
  String pickupCityId=(String)session.getAttribute("asmjRentalSearchPickupCityId");
  String dropCityId=(String)session.getAttribute("asmjRentalSearchDropCityId");
  String pickupAt=(String)session.getAttribute("asmjRentalSearchPickupAt");
  String returnAt=(String)session.getAttribute("asmjRentalSearchReturnAt");
  String journey=(String)session.getAttribute("asmjRentalSearchJourney");
  String mode=(String)session.getAttribute("asmjRentalSearchMode");
  String pickupAddress=(String)session.getAttribute("asmjRentalSearchPickupAddress");
  String dropAddress=(String)session.getAttribute("asmjRentalSearchDropAddress");
  if(pickupCityId==null || dropCityId==null || pickupAt==null || returnAt==null) return "redirect:/customer?error=searchExpired";
  model.addAttribute("resumeVehicleId", vehicleId==null?"":vehicleId);
  return publicCitySearch(pickupCityId,dropCityId,pickupAt,returnAt,
    journey==null?"ONE_WAY":journey,mode==null?"WITH_DRIVER":mode,
    pickupAddress,dropAddress,model,session,authentication);
 }
 @GetMapping("/rentals/search") public String searchPage(Model m){m.addAttribute("cities",cities.findByActiveTrueOrderByCityAsc());m.addAttribute("googleMapsBrowserKey",googleMapsBrowserKey);return "rental-search";}
 @PostMapping("/rentals/search") public String search(@RequestParam String pickupCityId,@RequestParam String dropCityId,@RequestParam String pickupAt,@RequestParam String returnAt,@RequestParam(defaultValue="ONE_WAY") String journey,@RequestParam(defaultValue="WITH_DRIVER") String mode,@RequestParam(required=false) String pickupAddress,@RequestParam(required=false) String dropAddress,Model m,Authentication authentication){
  ServiceCity from=cities.findById(pickupCityId).filter(ServiceCity::isActive).orElse(null),to=cities.findById(dropCityId).filter(ServiceCity::isActive).orElse(null);
  if(from==null||to==null||!List.of("ONE_WAY","ROUND_TRIP").contains(journey)||!"WITH_DRIVER".equals(mode))return "redirect:/rentals/search?error=locations";
  LocalDateTime start,end;try{start=LocalDateTime.parse(pickupAt);end=LocalDateTime.parse(returnAt);}catch(Exception ex){return "redirect:/rentals/search?error=dates";}
  if(!end.isAfter(start)||start.isBefore(indiaNow()))return "redirect:/rentals/search?error=dates";
  List<Vehicle> found=new ArrayList<>();Map<String,String> pickupMap=new HashMap<>(),dropMap=new HashMap<>();
  for(Vehicle v:vehicles.findByStatus("APPROVED")){
   if(!"ACTIVE".equals(v.getOperationalStatus())||!v.isSupportsWithDriver()||!supportsJourney(v,journey)||overlaps(v,start,end))continue;
   String pk=from.getId()+"::",dk=to.getId()+"::";
   found.add(v);pickupMap.put(v.getId(),pk);dropMap.put(v.getId(),dk);
  }
  m.addAttribute("vehicles",found);m.addAttribute("pickupKeys",pickupMap);m.addAttribute("dropKeys",dropMap);
  m.addAttribute("pickupKey",from.getCity()+", "+from.getState());m.addAttribute("dropKey",to.getCity()+", "+to.getState());
  m.addAttribute("pickupAddress",safeMapAddress(pickupAddress));m.addAttribute("dropAddress",safeMapAddress(dropAddress));
  m.addAttribute("pickupAt",pickupAt);m.addAttribute("returnAt",returnAt);m.addAttribute("journey",journey);m.addAttribute("mode",mode);
  String estimatePickup=found.isEmpty()?from.getId()+"::"+(from.getPinCodes().isEmpty()?"":from.getPinCodes().get(0)):pickupMap.get(found.get(0).getId());
  String estimateDrop=found.isEmpty()?to.getId()+"::"+(to.getPinCodes().isEmpty()?"":to.getPinCodes().get(0)):dropMap.get(found.get(0).getId());
  addRentalEstimate(m,estimatePickup,estimateDrop,journey);
  addAvailableCoupons(m,found,authenticatedCustomer(authentication));
  return "rental-results";
 }
 @PostMapping("/rentals/book") public String requestBooking(Authentication a,@RequestParam String vehicleId,@RequestParam String pickupKey,@RequestParam String dropKey,@RequestParam String pickupAt,@RequestParam String returnAt,@RequestParam(defaultValue="ONE_WAY") String journey,@RequestParam(defaultValue="WITH_DRIVER") String mode,@RequestParam(required=false) String note,@RequestParam(required=false) String voucherCode,@RequestParam(required=false) String pickupAddress,@RequestParam(required=false) String dropAddress){UserAccount customer=me(a);Vehicle v=vehicles.findById(vehicleId).orElseThrow();LocalDateTime start=LocalDateTime.parse(pickupAt),end=LocalDateTime.parse(returnAt);
 if(!customer.hasGrantedRole("CUSTOMER")||!List.of("ONE_WAY","ROUND_TRIP").contains(journey)||!List.of("WITH_DRIVER","SELF_DRIVE").contains(mode)||!"APPROVED".equals(v.getStatus())||!"ACTIVE".equals(v.getOperationalStatus())||!supportsJourney(v,journey)||("WITH_DRIVER".equals(mode)&&!v.isSupportsWithDriver())||("SELF_DRIVE".equals(mode)&&!v.isSupportsSelfDrive())||!end.isAfter(start)||start.isBefore(indiaNow()))return "redirect:/rentals/search?error=unavailable";String lock=reservationLocks.tryAcquire(v.getId());if(lock==null)return "redirect:/rentals/search?error=busy";if(overlaps(v,start,end)){reservationLocks.release(v.getId(),lock);return "redirect:/rentals/search?error=busy";}
 RentalBooking b=new RentalBooking();b.setCustomerId(customer.getId());b.setVehicleId(v.getId());b.setVehicleOwnerId(v.getOwnerId());b.setManagingAgentId(v.getManagingAgentId());b.setRentalMode(mode);b.setRentalType(journey);b.setPickupAt(start);b.setReturnAt(end);b.setPickupAddress(safeMapAddress(pickupAddress).isBlank()?pickupKey:safeMapAddress(pickupAddress));b.setDropAddress(safeMapAddress(dropAddress).isBlank()?dropKey:safeMapAddress(dropAddress));String[] pkParts=pickupKey.split("::",2),dkParts=dropKey.split("::",2);if(pkParts.length==2&&dkParts.length==2){ServiceCity pc=cities.findById(pkParts[0]).orElse(null),dc=cities.findById(dkParts[0]).orElse(null);if(pc!=null&&dc!=null){String routeOrigin=safeMapAddress(pickupAddress).isBlank()?pc.getCity()+", "+pc.getState()+", India":safeMapAddress(pickupAddress);String routeDestination=safeMapAddress(dropAddress).isBlank()?dc.getCity()+", "+dc.getState()+", India":safeMapAddress(dropAddress);var routeEstimate=googleRoutes.estimate(routeOrigin,routeDestination);if(routeEstimate.isPresent()){double km=routeEstimate.get().distanceKm()*("ROUND_TRIP".equals(journey)?2:1);b.setEstimatedDistanceKm(km);b.setEstimatedAmount(rentalFares.estimate(km));b.setRouteDistanceSource("GOOGLE_ROUTES_API");}}}b.setStatus("REQUESTED");b.setPaymentStatus("PENDING");b.setPaymentNote(note);if(voucherCode!=null&&!voucherCode.isBlank()){RentalVoucher vx=vouchers.findByCodeIgnoreCase(voucherCode.trim()).orElse(null);if(!voucherEligible(vx,v,customer)){reservationLocks.release(v.getId(),lock);return "redirect:/rentals/search?error=voucher";}b.setVoucherId(vx.getId());b.setVoucherCode(vx.getCode());}try{bookings.save(b);}finally{reservationLocks.release(v.getId(),lock);}
 notifications.notifyAdmins("New rental booking enquiry","Customer "+customer.getName()+" requested vehicle "+v.getRegistrationNumber()+" from "+b.getPickupAddress()+" to "+b.getDropAddress()+".","/rentals/provider",b.getId(),"RENTAL_REQUEST");
 UserAccount owner=users.findById(v.getOwnerId()).orElse(null);if(owner!=null)notifications.notifyUser(owner.getId(),"New rental booking request","A customer requested "+v.getRegistrationNumber()+" for "+start+". Review and quote the booking.","/rentals/provider",b.getId(),"RENTAL_REQUEST");for(AgentVehicleAuthorization auth:authorizations.findByOwnerIdAndStatus(v.getOwnerId(),"APPROVED")){if(auth.getVehicleId().equals(v.getId())&&auth.getPermissions().contains("MANAGE_BOOKINGS"))notifications.notifyUser(auth.getAgentId(),"New partner vehicle booking","A customer requested a vehicle you are authorized to manage.","/rentals/provider",b.getId(),"RENTAL_REQUEST");}return "redirect:/rentals/my-bookings?requested";}
 @GetMapping("/rentals/my-bookings") public String customerBookings(Authentication a,Model m){m.addAttribute("bookings",bookings.findByCustomerIdOrderByCreatedAtDesc(me(a).getId()));return "rental-bookings";}
 @GetMapping("/rentals/provider") public String providerBookings(Authentication a,Model m){UserAccount u=me(a);if(!u.hasGrantedRole("FLEET_OWNER")&&!u.hasGrantedRole("TRAVEL_AGENT"))return "access-denied";List<RentalBooking> rows=new ArrayList<>(bookings.findByVehicleOwnerIdOrManagingAgentIdOrderByCreatedAtDesc(u.getId(),u.getId()));if(u.hasGrantedRole("TRAVEL_AGENT")){for(AgentVehicleAuthorization auth:authorizations.findByAgentIdAndStatus(u.getId(),"APPROVED")){if(auth.getPermissions().contains("MANAGE_BOOKINGS"))for(RentalBooking b:bookings.findByVehicleIdAndStatusIn(auth.getVehicleId(),List.of("REQUESTED","ACCEPTED","DRIVER_ASSIGNED","DRIVER_DECLINED","DRIVER_ACCEPTED","IN_PROGRESS","COMPLETED_PENDING_PAYMENT","PAYMENT_DISPUTED")))if(rows.stream().noneMatch(x->x.getId().equals(b.getId())))rows.add(b);}}m.addAttribute("bookings",rows);m.addAttribute("drivers",users.findAll().stream().filter(x->x.hasGrantedRole("DRIVER")&&"APPROVED".equals(x.getStatus())&&x.isMobileVerified()&&(u.getId().equals(x.getFleetOwnerId())||u.hasGrantedRole("TRAVEL_AGENT"))).toList());return "rental-provider-bookings";}
 @PostMapping("/rentals/{id}/reject") public String reject(Authentication a,@PathVariable String id,@RequestParam(required=false) String reason){UserAccount u=me(a);RentalBooking b=bookings.findById(id).orElseThrow();Vehicle v=vehicles.findById(b.getVehicleId()).orElseThrow();if(!manages(u,v,"MANAGE_BOOKINGS")||!"REQUESTED".equals(b.getStatus()))return "redirect:/rentals/provider?error=reject";b.setStatus("REJECTED");b.setPaymentNote(reason);bookings.save(b);notifications.notifyUser(b.getCustomerId(),"Rental request declined","The provider could not accept this request. Please search for another vehicle.","/rentals/search",b.getId(),"RENTAL_REJECTED");notifications.notifyAdmins("Rental booking declined",u.getName()+" declined rental booking "+b.getId()+".","/rentals/provider",b.getId(),"RENTAL_DECLINED");return "redirect:/rentals/provider?rejected";}
 @PostMapping("/rentals/{id}/cancel") public String cancel(Authentication a,@PathVariable String id){UserAccount c=me(a);RentalBooking b=bookings.findById(id).orElseThrow();if(!c.getId().equals(b.getCustomerId())||!"REQUESTED".equals(b.getStatus()))return "redirect:/rentals/my-bookings?error=cancel";b.setStatus("CANCELLED");bookings.save(b);notifications.notifyUser(b.getVehicleOwnerId(),"Rental request cancelled","Customer cancelled a pending rental request.","/rentals/provider",b.getId(),"RENTAL_CANCELLED");notifications.notifyAdmins("Rental booking cancelled","Customer "+c.getName()+" cancelled rental booking "+b.getId()+".","/rentals/provider",b.getId(),"RENTAL_CANCELLED");return "redirect:/rentals/my-bookings?cancelled";}
 @PostMapping("/rentals/{id}/accept") public String accept(Authentication a,@PathVariable String id,@RequestParam double quotedAmount,@RequestParam(required=false) String driverId,@RequestParam(required=false) String paymentInstructions,@RequestParam(defaultValue="NONE") String providerDiscountType,@RequestParam(defaultValue="0") double providerDiscountValue){
  UserAccount u=me(a);RentalBooking b=bookings.findById(id).orElseThrow();Vehicle v=vehicles.findById(b.getVehicleId()).orElseThrow();
  if(!manages(u,v,"MANAGE_BOOKINGS")||!"REQUESTED".equals(b.getStatus())||!Double.isFinite(quotedAmount)||quotedAmount<=0)return "redirect:/rentals/provider?error=accept";
  String lock=reservationLocks.tryAcquire(v.getId());if(lock==null)return "redirect:/rentals/provider?error=busy";
  double payable=quotedAmount;
  try{
   if(overlapsExcept(v,b))return "redirect:/rentals/provider?error=overlap";
   if("WITH_DRIVER".equals(b.getRentalMode())){
    if(!providerOwns(u,v)&&!authorizationService.canManage(u.getId(),v.getId(),"ASSIGN_DRIVER"))return "redirect:/rentals/provider?error=permission";
    UserAccount d=users.findById(driverId==null?"":driverId).orElse(null);
    if(d==null||!d.hasGrantedRole("DRIVER")||!"APPROVED".equals(d.getStatus())||!d.isMobileVerified()||!d.isAvailable()||(!u.getId().equals(d.getFleetOwnerId())&&!u.getId().equals(v.getOwnerId())))return "redirect:/rentals/provider?error=driver";
    b.setAssignedDriverId(d.getId());b.setAssignedDriverName(d.getName());b.setStatus("DRIVER_ASSIGNED");
    b.setAssignedVehicleId(v.getId());b.setAssignedVehicleNumber(v.getRegistrationNumber());
    notifications.notifyUser(d.getId(),"Rental assignment","A rental booking has been assigned to you. Please accept or decline.","/rentals/driver",b.getId(),"RENTAL_DRIVER_ASSIGNMENT");
   } else {b.setAssignedVehicleId(v.getId());b.setAssignedVehicleNumber(v.getRegistrationNumber());b.setStatus("ACCEPTED");}
   b.setOriginalQuotedAmount(quotedAmount);payable=quotedAmount;if(!List.of("NONE","PERCENT","FIXED").contains(providerDiscountType)||!Double.isFinite(providerDiscountValue)||providerDiscountValue<0||("PERCENT".equals(providerDiscountType)&&providerDiscountValue>100))return "redirect:/rentals/provider?error=discount";double providerOff="PERCENT".equals(providerDiscountType)?quotedAmount*providerDiscountValue/100.0:("FIXED".equals(providerDiscountType)?providerDiscountValue:0);providerOff=Math.min(quotedAmount,Math.max(0,providerOff));b.setProviderDiscountAmount(providerOff);payable-=providerOff;if(b.getVoucherId()!=null){RentalVoucher vx=vouchers.findById(b.getVoucherId()).orElse(null);UserAccount couponCustomer=users.findById(b.getCustomerId()).orElse(null);if(!voucherEligibleForExistingBooking(vx,v,couponCustomer,b.getId()))return "redirect:/rentals/provider?error=voucher";double off=discount(vx,payable);if(off<=0)return "redirect:/rentals/provider?error=voucher";b.setDiscountAmount(off);payable-=off;vx.setRedeemedCount(vx.getRedeemedCount()+1);vouchers.save(vx);}b.setDiscountAmount(b.getDiscountAmount()+providerOff);b.setQuotedAmount(payable);if(b.getEstimatedDistanceKm()!=null&&b.getEstimatedDistanceKm()>0){b.setAgreedPerKmRate(rentalFares.ratePerKm());b.setIncludedKmSnapshot(rentalFares.includedKm());b.setMinimumFareSnapshot(rentalFares.minimumFare());b.setFareBaseComponent(rentalFares.baseComponentForAgreedQuote(payable,b.getEstimatedDistanceKm()));}else{b.setAgreedPerKmRate(0);b.setFareBaseComponent(payable);}String paymentInfo=paymentInstructions==null||paymentInstructions.isBlank()?v.getPaymentInstructions():paymentInstructions.trim();b.setProviderPaymentInstructions(paymentInfo==null?null:paymentInfo.substring(0,Math.min(1000,paymentInfo.length())));b.setBookingAcceptedById(u.getId());b.setBookingAcceptedByRole(u.hasGrantedRole("TRAVEL_AGENT")?"TRAVEL_AGENT":"VEHICLE_OWNER");bookings.save(b);
  } finally {reservationLocks.release(v.getId(),lock);}
  notifications.notifyUser(b.getCustomerId(),"Rental request accepted","Your rental request was accepted. Original fare: ₹"+quotedAmount+", discount: ₹"+b.getDiscountAmount()+", payable: ₹"+payable,"/rentals/my-bookings",b.getId(),"RENTAL_ACCEPTED");notifications.notifyAdmins("Rental booking accepted",u.getName()+" accepted booking "+b.getId()+" for vehicle "+v.getRegistrationNumber()+". Payable ₹"+payable,"/rentals/provider",b.getId(),"RENTAL_ACCEPTED");return "redirect:/rentals/provider?accepted";
 }
 private boolean overlapsExcept(Vehicle v,RentalBooking current){return bookings.findByVehicleIdAndStatusIn(v.getId(),List.of("REQUESTED","ACCEPTED","DRIVER_ASSIGNED","DRIVER_DECLINED","DRIVER_ACCEPTED","IN_PROGRESS","COMPLETED_PENDING_PAYMENT")).stream().anyMatch(x->!x.getId().equals(current.getId())&&x.getPickupAt().isBefore(current.getReturnAt())&&x.getReturnAt().isAfter(current.getPickupAt()));}
 @PostMapping("/rentals/{id}/driver/reassign") public String reassignDriver(Authentication a,@PathVariable String id,@RequestParam String driverId){UserAccount u=me(a);RentalBooking b=bookings.findById(id).orElseThrow();Vehicle v=vehicles.findById(b.getVehicleId()).orElseThrow();if(!manages(u,v,"MANAGE_BOOKINGS")||(!providerOwns(u,v)&&!authorizationService.canManage(u.getId(),v.getId(),"ASSIGN_DRIVER"))||!"DRIVER_DECLINED".equals(b.getStatus()))return "redirect:/rentals/provider?error=permission";UserAccount d=users.findById(driverId).orElse(null);if(d==null||!d.hasGrantedRole("DRIVER")||!"APPROVED".equals(d.getStatus())||!d.isMobileVerified()||!d.isAvailable()||(!u.getId().equals(d.getFleetOwnerId())&&!u.getId().equals(v.getOwnerId())))return "redirect:/rentals/provider?error=driver";b.setAssignedDriverId(d.getId());b.setAssignedDriverName(d.getName());b.setStatus("DRIVER_ASSIGNED");bookings.save(b);notifications.notifyUser(d.getId(),"New rental assignment","A rental booking has been reassigned to you. Please respond.","/rentals/driver",b.getId(),"RENTAL_DRIVER_ASSIGNMENT");return "redirect:/rentals/provider?reassigned";}
 @PostMapping("/rentals/{id}/driver/respond") public String driverRespond(Authentication a,@PathVariable String id,@RequestParam String response){UserAccount d=me(a);RentalBooking b=bookings.findById(id).orElseThrow();if(!d.getId().equals(b.getAssignedDriverId())||!"DRIVER_ASSIGNED".equals(b.getStatus())||!List.of("ACCEPT","DECLINE").contains(response))return "redirect:/rentals/driver?error=denied";if("ACCEPT".equals(response)){b.setStatus("DRIVER_ACCEPTED");notifications.notifyUser(b.getCustomerId(),"Driver accepted","Your assigned driver accepted the rental.","/rentals/my-bookings",b.getId(),"RENTAL_DRIVER_ACCEPTED");notifications.notifyAdmins("Rental driver accepted","Driver "+d.getName()+" accepted rental booking "+b.getId()+".","/rentals/provider",b.getId(),"RENTAL_DRIVER_ACCEPTED");if(b.getBookingAcceptedById()!=null)notifications.notifyUser(b.getBookingAcceptedById(),"Driver accepted assignment","The assigned driver accepted the rental.","/rentals/provider",b.getId(),"RENTAL_DRIVER_ACCEPTED");}else{b.setStatus("DRIVER_DECLINED");notifications.notifyUser(b.getVehicleOwnerId(),"Driver declined","Please assign another driver or contact the customer.","/rentals/provider",b.getId(),"RENTAL_DRIVER_DECLINED");notifications.notifyAdmins("Rental driver declined","Driver "+d.getName()+" declined rental booking "+b.getId()+". A replacement is required.","/rentals/provider",b.getId(),"RENTAL_DRIVER_DECLINED");if(b.getBookingAcceptedById()!=null&&!b.getBookingAcceptedById().equals(b.getVehicleOwnerId()))notifications.notifyUser(b.getBookingAcceptedById(),"Driver declined","Please assign another driver or contact the customer.","/rentals/provider",b.getId(),"RENTAL_DRIVER_DECLINED");}bookings.save(b);return "redirect:/rentals/driver";}
 @GetMapping("/rentals/driver") public String driverBookings(Authentication a,Model m){m.addAttribute("bookings",bookings.findByAssignedDriverIdOrderByCreatedAtDesc(me(a).getId()));return "rental-driver";}
 @PostMapping("/rentals/{id}/journey/start") public String startJourney(Authentication a,@PathVariable String id,@RequestParam double startKm){
  UserAccount d=me(a);RentalBooking b=bookings.findById(id).orElseThrow();
  if(!d.getId().equals(b.getAssignedDriverId())||!"DRIVER_ACCEPTED".equals(b.getStatus())||!Double.isFinite(startKm)||startKm<0)
   return "redirect:/rentals/driver?error=start";
  // Rental pickup times are entered and stored as India-local wall-clock times.
  // Render instances may run in UTC, so compare in the platform's business timezone.
  LocalDateTime indiaNow=LocalDateTime.now(ZoneId.of("Asia/Kolkata"));
  if(b.getPickupAt()!=null&&indiaNow.isBefore(b.getPickupAt()))return "redirect:/rentals/driver?error=early";
  b.setStartKm(startKm);b.setJourneyStartedAt(Instant.now());b.setStatus("IN_PROGRESS");bookings.save(b);return "redirect:/rentals/driver?started";
 }
 @PostMapping("/rentals/{id}/journey/complete") public String completeJourney(Authentication a,@PathVariable String id,@RequestParam double endKm){UserAccount d=me(a);RentalBooking b=bookings.findById(id).orElseThrow();if(!d.getId().equals(b.getAssignedDriverId())||!"IN_PROGRESS".equals(b.getStatus())||b.getStartKm()==null||!Double.isFinite(endKm)||endKm<=b.getStartKm()||endKm-b.getStartKm()>5000)return "redirect:/rentals/driver?error=odometer";b.setEndKm(endKm);b.setActualDistanceKm(endKm-b.getStartKm());b.setJourneyCompletedAt(Instant.now());double gross=b.getEstimatedDistanceKm()!=null&&b.getEstimatedDistanceKm()>0&&b.getAgreedPerKmRate()>0?rentalFares.finalFare(b.getFareBaseComponent()+Math.max(0,b.getDiscountAmount()),b.getActualDistanceKm(),b.getAgreedPerKmRate(),b.getIncludedKmSnapshot(),b.getMinimumFareSnapshot()):b.getQuotedAmount()+Math.max(0,b.getDiscountAmount()); double discount=Math.min(Math.max(0,b.getDiscountAmount()),gross); b.setInvoiceGrossFare(gross); b.setInvoiceAppliedDiscount(discount); b.setFinalAmount(Math.max(0,Math.round((gross-discount)*100.0)/100.0));b.setInvoiceNumber("ASMJ-RNT-"+b.getId().substring(Math.max(0,b.getId().length()-8)).toUpperCase(Locale.ROOT));b.setInvoiceStatus("ISSUED");b.setStatus("COMPLETED_PENDING_PAYMENT");bookings.save(b);notifications.notifyAdmins("Rental invoice issued","Rental booking "+b.getId()+" completed. Final amount ₹"+b.getFinalAmount()+".","/rentals/provider",b.getId(),"RENTAL_INVOICE_ISSUED");notifications.notifyUser(b.getCustomerId(),"Rental invoice ready","Your journey is complete. Invoice "+b.getInvoiceNumber()+" amount ₹"+b.getFinalAmount()+" is ready.","/rentals/"+b.getId()+"/invoice.pdf",b.getId(),"RENTAL_INVOICE");notifications.notifyUser(b.getVehicleOwnerId(),"Rental completed","Journey completed; customer invoice issued.","/rentals/provider",b.getId(),"RENTAL_COMPLETED");return "redirect:/rentals/driver?completed";}
 @PostMapping("/rentals/{id}/self-drive/complete") public String completeSelfDrive(Authentication a,@PathVariable String id,@RequestParam double startKm,@RequestParam double endKm,@RequestParam double finalAmount){UserAccount u=me(a);RentalBooking b=bookings.findById(id).orElseThrow();Vehicle v=vehicles.findById(b.getVehicleId()).orElseThrow();if(!manages(u,v,"MANAGE_BOOKINGS")||!"ACCEPTED".equals(b.getStatus())||!"SELF_DRIVE".equals(b.getRentalMode())||(b.getReturnAt()!=null&&indiaNow().isBefore(b.getReturnAt()))||!Double.isFinite(startKm)||!Double.isFinite(endKm)||endKm<=startKm||endKm-startKm>5000||!Double.isFinite(finalAmount)||finalAmount<=0)return "redirect:/rentals/provider?error=selfDrive";b.setStartKm(startKm);b.setEndKm(endKm);b.setActualDistanceKm(endKm-startKm);b.setJourneyStartedAt(null);b.setJourneyCompletedAt(Instant.now());b.setInvoiceGrossFare(finalAmount);b.setInvoiceAppliedDiscount(0.0);b.setFinalAmount(finalAmount);b.setInvoiceNumber("ASMJ-RNT-"+b.getId().substring(Math.max(0,b.getId().length()-8)).toUpperCase(Locale.ROOT));b.setInvoiceStatus("ISSUED");b.setStatus("COMPLETED_PENDING_PAYMENT");bookings.save(b);notifications.notifyAdmins("Rental invoice issued","Rental booking "+b.getId()+" completed. Final amount ₹"+b.getFinalAmount()+".","/rentals/provider",b.getId(),"RENTAL_INVOICE_ISSUED");notifications.notifyUser(b.getCustomerId(),"Rental invoice ready","Your self-drive rental is complete. Invoice "+b.getInvoiceNumber()+" amount ₹"+finalAmount+" is ready.","/rentals/"+b.getId()+"/invoice.pdf",b.getId(),"RENTAL_INVOICE");return "redirect:/rentals/provider?invoiceIssued";}
 @GetMapping("/rentals/{id}/payment-proof") public String rentalPaymentProof(Authentication a,@PathVariable String id){UserAccount u=me(a);RentalBooking b=bookings.findById(id).orElseThrow();if(!u.hasGrantedRole("ADMIN")&&!u.getId().equals(b.getCustomerId())&&!u.getId().equals(b.getAssignedDriverId())&&!(vehicles.findById(b.getVehicleId()).map(v->manages(u,v,"MANAGE_BOOKINGS")).orElse(false)))return "redirect:/access-denied";String url=uploads.deliveryUrl(b.getPaymentProof());return url==null?"redirect:/payments?proofError":"redirect:"+url;}
 @PostMapping("/rentals/{id}/payment/report") public String reportPayment(Authentication a,@PathVariable String id,@RequestParam String method,@RequestParam(required=false) String reference,@RequestParam(required=false) String note,@RequestParam(required=false) MultipartFile proof){UserAccount c=me(a);RentalBooking b=bookings.findById(id).orElseThrow();if(!c.getId().equals(b.getCustomerId())||!"COMPLETED_PENDING_PAYMENT".equals(b.getStatus())||!List.of("UPI","CASH","BANK_TRANSFER").contains(method))return "redirect:/rentals/my-bookings?error=payment";if(("UPI".equals(method)||"BANK_TRANSFER".equals(method))&&(reference==null||reference.isBlank()||proof==null||proof.isEmpty()))return "redirect:/rentals/my-bookings?error=reference";if(proof!=null&&!proof.isEmpty()){try{UploadedAsset uploaded=uploads.upload(proof,"asmj-ride/rental-payment-proofs/"+id,"RENTAL_PAYMENT_PROOF",true);b.setPaymentProof(uploaded);}catch(RuntimeException ex){return "redirect:/rentals/my-bookings?error=proof";}}b.setPaymentMethod(method);b.setPaymentReference(reference);b.setPaymentNote(note);b.setPaymentReportedAt(Instant.now());String previousPaymentStatus=b.getPaymentStatus();b.setPaymentStatus("REPORTED");b.addPaymentStatusEvent(previousPaymentStatus,"REPORTED",c.getEmail(),"Customer reported "+method+" payment; reference="+(reference==null?"":reference.trim()));bookings.save(b);notifications.notifyAdmins("Rental payment reported","Customer reported "+method+" payment for rental booking "+b.getId()+".","/payments",b.getId(),"RENTAL_PAYMENT_REPORTED");notifications.notifyUser(b.getVehicleOwnerId(),"Rental payment reported","Customer reports payment by "+method+". Verify receipt before marking paid.","/payments",b.getId(),"RENTAL_PAYMENT_REPORTED");if(b.getBookingAcceptedById()!=null&&!b.getBookingAcceptedById().equals(b.getVehicleOwnerId()))notifications.notifyUser(b.getBookingAcceptedById(),"Rental payment reported","Customer reports payment. Verify receipt before marking paid.","/payments",b.getId(),"RENTAL_PAYMENT_REPORTED");if(b.getAssignedDriverId()!=null)notifications.notifyUser(b.getAssignedDriverId(),"Rental payment reported","Customer submitted payment details for your rental. Review the transaction reference and screenshot in Driver Rentals.","/rentals/driver",b.getId(),"RENTAL_PAYMENT_REPORTED");return "redirect:/rentals/my-bookings?reported";}
 @PostMapping("/rentals/{id}/payment/verify") public String verifyPayment(Authentication a,@PathVariable String id,@RequestParam String decision,@RequestParam(required=false) String reason){
  UserAccount u=me(a);RentalBooking b=bookings.findById(id).orElseThrow();Vehicle v=vehicles.findById(b.getVehicleId()).orElseThrow();
  if(!u.hasGrantedRole("DRIVER")||!u.getId().equals(b.getAssignedDriverId()))return "redirect:/access-denied";
  if(!"REPORTED".equals(b.getPaymentStatus())||!("VERIFY".equals(decision)||"DISPUTE".equals(decision)))return "redirect:/payments?error";
  String note=reason==null?"":reason.trim();if("DISPUTE".equals(decision)&&(note.isBlank()||note.length()>500))return "redirect:/payments?error";
  String next="VERIFY".equals(decision)?"VERIFIED":"DISPUTED";
  var q=org.springframework.data.mongodb.core.query.Query.query(org.springframework.data.mongodb.core.query.Criteria.where("_id").is(id).and("paymentStatus").is("REPORTED"));
  var update=new org.springframework.data.mongodb.core.query.Update().set("paymentStatus",next).push("paymentStatusHistory",new PaymentStatusEvent("REPORTED",next,u.getEmail(),"VERIFY".equals(decision)?"Assigned driver verified receipt":note));
  if("VERIFY".equals(decision))update.set("paymentVerifiedAt",Instant.now()).set("paymentVerifiedById",u.getId()).set("status","COMPLETED").unset("paymentDisputeReason");else update.set("paymentDisputeReason",note);
  if(mongo.updateFirst(q,update,RentalBooking.class).getModifiedCount()!=1)return "redirect:/payments?error";
  notifications.notifyAdmins("Rental payment verification update","Rental payment for booking "+id+" is now "+next+".","/payments",id,"RENTAL_PAYMENT_VERIFIED");
  notifications.notifyUser(b.getCustomerId(),"Rental payment update","Payment status: "+next,"/bills",id,"RENTAL_PAYMENT_UPDATE");return "redirect:/rentals/driver?updated";
 }
 @PostMapping("/rentals/{id}/review") public String review(Authentication a,@PathVariable String id,@RequestParam int vehicleRating,@RequestParam int providerRating,@RequestParam(required=false,defaultValue="0") int driverRating,@RequestParam(required=false) String comment){UserAccount c=me(a);RentalBooking b=bookings.findById(id).orElseThrow();if(!c.getId().equals(b.getCustomerId())||!"COMPLETED".equals(b.getStatus())||reviews.findByBookingId(id).isPresent()||vehicleRating<1||vehicleRating>5||providerRating<1||providerRating>5||("WITH_DRIVER".equals(b.getRentalMode())&&(driverRating<1||driverRating>5)))return "redirect:/rentals/my-bookings?error=review";RentalReview r=new RentalReview();r.setBookingId(id);r.setCustomerId(c.getId());r.setVehicleId(b.getVehicleId());r.setOwnerId(b.getVehicleOwnerId());r.setAgentId("TRAVEL_AGENT".equals(b.getBookingAcceptedByRole())?b.getBookingAcceptedById():b.getManagingAgentId());r.setDriverId(b.getAssignedDriverId());r.setVehicleRating(vehicleRating);r.setProviderRating(providerRating);r.setDriverRating(driverRating);r.setComment(comment);reviews.save(r);b.setReviewStatus("SUBMITTED");bookings.save(b);notifications.notifyAdmins("New rental review","Customer submitted a review for rental booking "+b.getId()+".","/rentals/provider",b.getId(),"RENTAL_REVIEW");if(b.getAssignedDriverId()!=null)notifications.notifyUser(b.getAssignedDriverId(),"New customer review","A customer reviewed your completed rental journey.","/rentals/driver",b.getId(),"RENTAL_REVIEW");return "redirect:/rentals/my-bookings?reviewed";}
}
