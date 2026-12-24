package in.asmj.ride.web;
import in.asmj.ride.model.*;
import in.asmj.ride.repo.*;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.time.*;
import java.util.*;
@Controller
public class PasswordResetController {
 private final UserAccountRepository users; private final PasswordResetRequestRepository requests;
 private final PasswordEncoder encoder; private final MongoTemplate mongo; private final in.asmj.ride.service.RideNotificationService notifications; private final java.security.SecureRandom random=new java.security.SecureRandom();
 private final int codeMinutes, maxAttempts;
 public PasswordResetController(UserAccountRepository u,PasswordResetRequestRepository r,PasswordEncoder e,MongoTemplate m,in.asmj.ride.service.RideNotificationService n,@org.springframework.beans.factory.annotation.Value("${app.password-reset.code-minutes:30}") int minutes,@org.springframework.beans.factory.annotation.Value("${app.password-reset.max-attempts:5}") int attempts){users=u;requests=r;encoder=e;mongo=m;notifications=n;codeMinutes=Math.max(5,Math.min(120,minutes));maxAttempts=Math.max(3,Math.min(10,attempts));}
 private String email(String v){return v==null?"":v.trim().toLowerCase(Locale.ROOT);}
 private Query active(String id,String hash,Instant now){return Query.query(Criteria.where("_id").is(id).and("status").is("ISSUED").and("codeHash").is(hash).and("expiresAt").gt(now).and("attempts").lt(maxAttempts));}
 @GetMapping("/forgot-password") public String forgot(){return "forgot-password";}
 @PostMapping("/forgot-password") public String request(@RequestParam String email,RedirectAttributes r){
  String e=email(email); users.findByEmailIgnoreCase(e).filter(u->!"SUSPENDED".equals(u.getStatus())&&!"REJECTED".equals(u.getStatus())).ifPresent(u->{
   Query q=Query.query(Criteria.where("_id").is(u.getId()));
   Update update=new Update().set("email",e).set("requestedAt",Instant.now()).set("status","REQUESTED").unset("codeHash").unset("expiresAt").set("attempts",0);
   mongo.upsert(q,update,PasswordResetRequest.class); notifications.notifyAdmins("Password reset requested","A password reset request requires identity verification.","/admin/password-resets",null,"PASSWORD_RESET_REQUESTED");
  });
  r.addFlashAttribute("message","If the account is eligible, contact ASMJ Rides support for your reset code. Do not share it with anyone else.");return "redirect:/forgot-password";
 }
 @GetMapping("/reset-password") public String reset(Model model){model.addAttribute("codeMinutes",codeMinutes);return "reset-password";}
 @PostMapping("/reset-password") public String reset(@RequestParam String email,@RequestParam String code,@RequestParam String password,@RequestParam String confirm,RedirectAttributes r){
  String e=email(email); if(!password.equals(confirm)||password.length()<8||password.length()>128||code==null||!code.matches("[0-9]{6}")){r.addFlashAttribute("error","Enter a six-digit code and matching passwords of 8–128 characters.");return "redirect:/reset-password";}
  UserAccount u=users.findByEmailIgnoreCase(e).orElse(null); if(u==null||"SUSPENDED".equals(u.getStatus())||"REJECTED".equals(u.getStatus())){r.addFlashAttribute("error","The code is invalid or expired.");return "redirect:/reset-password";}
  PasswordResetRequest pr=requests.findById(u.getId()).orElse(null); Instant now=Instant.now();
  if(pr==null||pr.codeHash==null||!"ISSUED".equals(pr.status)||pr.expiresAt==null||!pr.expiresAt.isAfter(now)||pr.attempts>=maxAttempts){r.addFlashAttribute("error","The code is invalid or expired. Request a new code from support.");return "redirect:/reset-password";}
  Query q=active(u.getId(),pr.codeHash,now);
  if(!encoder.matches(code,pr.codeHash)){
   mongo.updateFirst(q,new Update().inc("attempts",1),PasswordResetRequest.class);
   r.addFlashAttribute("error","The code is invalid or expired.");return "redirect:/reset-password";
  }
  // Claim the code atomically before changing the password; concurrent requests cannot reuse it.
  var claimed=mongo.updateFirst(q,new Update().set("status","COMPLETED").set("completedAt",now).unset("codeHash"),PasswordResetRequest.class);
  if(claimed.getModifiedCount()!=1){r.addFlashAttribute("error","The code was already used or expired.");return "redirect:/reset-password";}
  Query uq=Query.query(Criteria.where("_id").is(u.getId()).and("status").nin("SUSPENDED","REJECTED"));
  if(mongo.updateFirst(uq,new Update().set("passwordHash",encoder.encode(password)),UserAccount.class).getModifiedCount()!=1){r.addFlashAttribute("error","Account could not be updated. Contact support.");return "redirect:/reset-password";}
  r.addFlashAttribute("success","Password updated. Please sign in again.");return "redirect:/login";
 }
 @GetMapping("/admin/password-resets") public String admin(Model m){m.addAttribute("requests",requests.findAllByOrderByRequestedAtDesc());m.addAttribute("codeMinutes",codeMinutes);m.addAttribute("maxAttempts",maxAttempts);return "admin-password-resets";}
 @PostMapping("/admin/password-resets/{id}/issue") public String issue(@PathVariable String id,Authentication a,RedirectAttributes r){
  UserAccount u=users.findById(id).orElse(null);if(u==null||"SUSPENDED".equals(u.getStatus())||"REJECTED".equals(u.getStatus())){r.addFlashAttribute("error","Account is not eligible.");return "redirect:/admin/password-resets";}
  String code=String.format("%06d",random.nextInt(1000000));Instant now=Instant.now();
  Query q=Query.query(Criteria.where("_id").is(id).and("status").is("REQUESTED"));
  Update up=new Update().set("status","ISSUED").set("codeHash",encoder.encode(code)).set("issuedAt",now).set("expiresAt",now.plusSeconds(codeMinutes*60L)).set("issuedBy",a.getName()).set("attempts",0);
  if(mongo.updateFirst(q,up,PasswordResetRequest.class).getModifiedCount()!=1){r.addFlashAttribute("error","Request is no longer pending.");return "redirect:/admin/password-resets";}
  r.addFlashAttribute("code",code);r.addFlashAttribute("account",u.getEmail());return "redirect:/admin/password-resets";
 }
 @PostMapping("/admin/password-resets/{id}/reject") public String reject(@PathVariable String id){Query q=Query.query(Criteria.where("_id").is(id).and("status").in("REQUESTED","ISSUED"));mongo.updateFirst(q,new Update().set("status","REJECTED").unset("codeHash"),PasswordResetRequest.class);return "redirect:/admin/password-resets";}
}