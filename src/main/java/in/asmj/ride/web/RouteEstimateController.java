package in.asmj.ride.web;

import in.asmj.ride.service.GoogleRoutesService;
import in.asmj.ride.service.RentalFareService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class RouteEstimateController {
    private final GoogleRoutesService routes; private final RentalFareService fares;
    public RouteEstimateController(GoogleRoutesService routes,RentalFareService fares){this.routes=routes;this.fares=fares;}
    @GetMapping("/api/routes/estimate")
    public ResponseEntity<Map<String,Object>> estimate(@RequestParam String origin,@RequestParam String destination,@RequestParam(defaultValue="ONE_WAY") String journey){
        if(origin.length()>180||destination.length()>180||origin.isBlank()||destination.isBlank()||!java.util.List.of("ONE_WAY","ROUND_TRIP").contains(journey)) return ResponseEntity.badRequest().body(Map.of("available",false,"message","Enter valid pickup and destination cities."));
        var estimate=routes.estimate(origin,destination);
        if(estimate.isEmpty()) return ResponseEntity.ok(Map.of("available",false,"message",routes.isConfigured()?"Google Maps could not calculate this route. Check the city names and Routes API configuration.":"Route estimates are not configured yet. Add GOOGLE_ROUTES_API_KEY in Render to enable automatic road distance."));
        var r=estimate.get(); double multiplier="ROUND_TRIP".equals(journey)?2:1; double totalKm=Math.round(r.distanceKm()*multiplier*10.0)/10.0; Map<String,Object> out=new LinkedHashMap<>();out.put("available",true);out.put("oneWayDistanceKm",r.distanceKm());out.put("distanceKm",totalKm);out.put("durationMinutes",(int)Math.ceil(r.durationMinutes()*multiplier));out.put("estimatedFare",fares.estimate(totalKm));out.put("encodedPolyline",r.encodedPolyline());return ResponseEntity.ok(out);
    }
}
