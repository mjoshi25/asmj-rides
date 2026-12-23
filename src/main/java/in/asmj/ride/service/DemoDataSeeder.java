package in.asmj.ride.service;

import in.asmj.ride.model.*;
import in.asmj.ride.repo.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import java.util.*;

/** Creates fictional, clearly watermarked demo accounts and assets only when explicitly enabled. */
@Component
public class DemoDataSeeder implements CommandLineRunner {
    private final UserAccountRepository users; private final VehicleRepository vehicles;
    private final ServiceCityRepository cities; private final RouteDistanceRepository routes;
    private final PasswordEncoder encoder; private final String password; private final boolean enabled;

    public DemoDataSeeder(UserAccountRepository users,VehicleRepository vehicles,ServiceCityRepository cities,
                          RouteDistanceRepository routes,PasswordEncoder encoder,
                          @Value("${demo.seed.password:}") String password,
                          @Value("${demo.seed.enabled:false}") boolean enabled){
        this.users=users;this.vehicles=vehicles;this.cities=cities;this.routes=routes;this.encoder=encoder;this.password=password;this.enabled=enabled;
    }

    @Override public void run(String... args){
        if (!enabled) { System.out.println("ASMJ Ride demo seeding is disabled (DEMO_SEED_ENABLED is not true)."); return; }
        seedNow();
    }

    /** Safe to rerun from the Admin demo-data page; only reserved demo records are changed. */
    public void seedNow(){
        if (!enabled) throw new IllegalStateException("DEMO_SEED_ENABLED must be set to true for this Render service before seeding.");
        if(password==null||password.length()<12){throw new IllegalStateException("Demo seeding requires DEMO_SEED_PASSWORD with at least 12 characters.");}
        ServiceCity bhawanipatna=city("Bhawanipatna","Kalahandi","Odisha",List.of("766001"));
        ServiceCity kesinga=city("Kesinga","Kalahandi","Odisha",List.of("766012"));
        ServiceCity junagarh=city("Junagarh","Kalahandi","Odisha",List.of("766014"));
        ServiceCity bhubaneswar=city("Bhubaneswar","Khordha","Odisha",List.of("751001"));
        ServiceCity brahmapur=city("Brahmapur","Ganjam","Odisha",List.of("760004"));
        ServiceCity sambalpur=city("Sambalpur","Sambalpur","Odisha",List.of("768001"));
        seedRoute(bhawanipatna,"766001",brahmapur,"760004",270);
        seedRoute(bhawanipatna,"766001",bhubaneswar,"751001",360);
        seedRoute(bhawanipatna,"766001",kesinga,"766012",35);
        seedRoute(kesinga,"766012",sambalpur,"768001",155);
        seedRoute(junagarh,"766014",bhubaneswar,"751001",380);
        seedRoute(bhawanipatna,"766001",sambalpur,"768001",180);

        List<UserAccount> owners=new ArrayList<>();
        for(int i=1;i<=4;i++) owners.add(user("Demo Fleet Owner "+i,"demo.fleetowner"+i+"@example.invalid",String.format("00000000%02d",i),"FLEET_OWNER",null,List.of("IDENTITY","BUSINESS_REGISTRATION")));
        List<UserAccount> drivers=new ArrayList<>();
        for(int i=1;i<=4;i++) drivers.add(user("Demo Driver "+i,"demo.driver"+i+"@example.invalid",String.format("00000000%02d",i+10),"DRIVER",owners.get(i-1).getId(),List.of("IDENTITY","DRIVING_LICENCE")));
        user("Demo Customer 1","demo.customer1@example.invalid","0000000007","CUSTOMER",null,List.of());
        user("Demo Customer 2","demo.customer2@example.invalid","0000000008","CUSTOMER",null,List.of());
        user("Demo Customer 3","demo.customer3@example.invalid","0000000009","CUSTOMER",null,List.of());

        List<String> coverage=List.of(key(bhawanipatna,"766001"),key(kesinga,"766012"),key(junagarh,"766014"),key(bhubaneswar,"751001"),key(brahmapur,"760004"),key(sambalpur,"768001"));
        List<String> allRoutes=List.of(route(bhawanipatna,brahmapur),route(brahmapur,bhawanipatna),route(bhawanipatna,bhubaneswar),route(bhubaneswar,bhawanipatna),route(bhawanipatna,kesinga),route(kesinga,bhawanipatna),route(kesinga,sambalpur),route(sambalpur,kesinga),route(junagarh,bhubaneswar),route(bhubaneswar,junagarh),route(bhawanipatna,sambalpur),route(sambalpur,bhawanipatna),route(junagarh,kesinga),route(kesinga,junagarh));
        String[][] categories={{"CAR","Demo Compact Sedan"},{"CAR","Demo Family Sedan"},{"CAR","Demo SUV"},{"AUTO","Demo Passenger Auto"},{"BIKE","Demo Commuter Bike"},{"CAR","Demo Executive Sedan"},{"VAN","Demo Passenger Van"},{"BIKE","Demo City Scooter"}};
        String[] stems={"demo-car-01","demo-car-02","demo-car-03","demo-auto-04","demo-bike-05","demo-car-01","demo-car-02","demo-bike-05"};
        for(int i=0;i<8;i++){
            UserAccount owner=owners.get(i/2);
            UserAccount assignedDriver=(i%2==0)?drivers.get(i/2):null;
            List<String> routesForVehicle=(i==3||i==6)?List.of(route(bhawanipatna,kesinga),route(kesinga,bhawanipatna),route(junagarh,kesinga),route(kesinga,junagarh)):allRoutes;
            String registration = i < 5 ? String.format("OD08DEMO%03d", i+1) : String.format("OD08DM%04d", i+1);
            vehicle(owner,assignedDriver,categories[i][0],registration,categories[i][1],coverage,coverage,routesForVehicle,stems[i]);
        }
        System.out.println("ASMJ Ride demo seed completed. Demo accounts: 4 fleet owners, 4 drivers, 3 customers; 8 sample vehicles.");
    }

    private ServiceCity city(String name,String district,String state,List<String> pins){
        ServiceCity found=cities.findAllByOrderByCityAsc().stream().filter(c->name.equalsIgnoreCase(c.getCity())).findFirst().orElse(null);
        if(found!=null){if(found.getPinCodes()==null)found.setPinCodes(new ArrayList<>());boolean changed=false;if(!found.isActive()){found.setActive(true);changed=true;}for(String pin:pins)if(!found.getPinCodes().contains(pin)){found.getPinCodes().add(pin);changed=true;}if(changed)cities.save(found);return found;}
        ServiceCity c=new ServiceCity();c.setCity(name);c.setDistrict(district);c.setState(state);c.setPinCodes(new ArrayList<>(pins));c.setActive(true);return cities.save(c);
    }
    private void seedRoute(ServiceCity from,String fromPin,ServiceCity to,String toPin,double km){
        boolean exists=routes.findAll().stream().anyMatch(r->from.getId().equals(r.getSourceCityId())&&to.getId().equals(r.getDestinationCityId())&&fromPin.equals(r.getSourcePinCode())&&toPin.equals(r.getDestinationPinCode()));
        if(exists)return;RouteDistance r=new RouteDistance();r.setSourceCityId(from.getId());r.setSourceCity(from.getCity());r.setSourcePinCode(fromPin);r.setDestinationCityId(to.getId());r.setDestinationCity(to.getCity());r.setDestinationPinCode(toPin);r.setDistanceKm(km);r.setSourceNote("DEMO SAMPLE DISTANCE — verify with a current road-distance source before production use.");r.setActive(true);routes.save(r);
    }
    private UserAccount user(String name,String email,String mobile,String role,String fleetOwnerId,List<String> documentTypes){
        UserAccount u=users.findByEmailIgnoreCase(email).orElse(null);boolean fresh=u==null;
        if(u!=null&&!role.equals(u.getRole()))throw new IllegalStateException("Demo email already belongs to a different role: "+email);
        if(fresh){u=new UserAccount();u.setName(name);u.setEmail(email);u.setMobile(mobile);u.setPasswordHash(encoder.encode(password));u.setRole(role);u.setStatus("APPROVED");u.setAvailable("DRIVER".equals(role));}
        // Mark reserved demo records; repair approval on existing seeded records unless Admin suspended them.
        u.setSeededDemoData(true);
        if (!"SUSPENDED".equals(u.getStatus())) { u.setStatus("APPROVED"); if ("DRIVER".equals(role)) u.setAvailable(true); }u.setMobileVerified(true);if(u.getMobileVerifiedAt()==null)u.setMobileVerifiedAt(java.time.Instant.now());u.setMobileVerificationMethod("DEMO_SEED");
        if(fleetOwnerId!=null){u.setFleetOwnerId(fleetOwnerId);u.setFleetAssociationStatus("APPROVED");}
        if(u.getDocuments()==null)u.setDocuments(new ArrayList<>());
        for(String type:documentTypes){boolean exists=u.getDocuments().stream().anyMatch(d->type.equals(d.getCategory()));if(!exists){String file=email.substring(0,email.indexOf('@')).replaceFirst("^demo\\.","")+"-"+type.toLowerCase(Locale.ROOT).replace('_','-')+"-sample.pdf";u.getDocuments().add(asset(type,file,"application/pdf"));}}
        return users.save(u);
    }
    private void vehicle(UserAccount owner,UserAccount driver,String category,String reg,String model,List<String> pickups,List<String> drops,List<String> routeKeys,String imageStem){
        Vehicle v=vehicles.findAll().stream().filter(x->reg.equalsIgnoreCase(x.getRegistrationNumber())).findFirst().orElse(null);boolean fresh=v==null;if(fresh)v=new Vehicle();
        if(v.getPhotos()==null)v.setPhotos(new ArrayList<>());if(v.getDocuments()==null)v.setDocuments(new ArrayList<>());v.setSeededDemoData(true);v.setOwnerId(owner.getId());v.setCategory(category);v.setRegistrationNumber(reg);v.setModel(model);
        if(fresh){v.setStatus("APPROVED");v.setOperationalStatus("ACTIVE");}
        else if (!"SUSPENDED".equals(v.getStatus())) { v.setStatus("APPROVED"); if (!"BLOCKED".equals(v.getOperationalStatus())) v.setOperationalStatus("ACTIVE"); }
        if(driver!=null)v.setAssignedDriverId(driver.getId());else if(fresh)v.setAssignedDriverId(null);
        v.setPickupLocationKeys(pickups);v.setDropLocationKeys(drops);v.setAllowedRouteKeys(routeKeys);v.setSupportsOneWay(true);v.setSupportsRoundTrip(true);v.setSupportsWithDriver(true);
        ServiceCity base=cities.findAllByOrderByCityAsc().stream().filter(c->"Bhawanipatna".equals(c.getCity())).findFirst().orElse(null);if(base!=null){v.setBaseCityId(base.getId());v.setBaseCity(base.getCity());}
        if(v.getPhotos().stream().noneMatch(p->"VEHICLE_PHOTO".equals(p.getCategory())))v.getPhotos().add(asset("VEHICLE_PHOTO",imageStem+".svg","image/svg+xml"));
        if(v.getDocuments().stream().noneMatch(d->"RC".equals(d.getCategory())))v.getDocuments().add(asset("RC",imageStem+"-rc-sample.pdf","application/pdf"));
        if(v.getDocuments().stream().noneMatch(d->"INSURANCE".equals(d.getCategory())))v.getDocuments().add(asset("INSURANCE",imageStem+"-insurance-sample.pdf","application/pdf"));
        vehicles.save(v);
    }
    private UploadedAsset asset(String category,String filename,String mime){
        UploadedAsset a=new UploadedAsset();a.setCategory(category);a.setOriginalFilename(filename);a.setPublicId("demo:/demo-documents/"+filename);a.setSecureUrl("/demo-documents/"+filename);a.setResourceType(mime.startsWith("image/")?"image":"raw");a.setDeliveryType("upload");a.setContentType(mime);a.setVerificationStatus("VERIFIED");a.setAdminNote("Fictional demo sample — not a real identity, registration, licence or insurance document.");return a;
    }
    private String key(ServiceCity c,String pin){return c.getId()+"::"+pin;}
    private String route(ServiceCity from,ServiceCity to){return from.getId()+">"+to.getId();}
}
