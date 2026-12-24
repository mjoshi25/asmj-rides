package in.asmj.ride.config;
import in.asmj.ride.repo.UserAccountRepository;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
public class PasswordSessionFilter extends OncePerRequestFilter {
 private final UserAccountRepository users;
 public PasswordSessionFilter(UserAccountRepository users){this.users=users;}
 protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain)throws ServletException,IOException{
  var auth=SecurityContextHolder.getContext().getAuthentication();
  if(auth!=null&&auth.isAuthenticated()&&!(auth instanceof AnonymousAuthenticationToken)){
   var u=users.findByEmailIgnoreCase(auth.getName()).orElse(null);
   HttpSession session=req.getSession(false);
   if(u==null||u.getPasswordHash()==null){if(session!=null)session.invalidate();SecurityContextHolder.clearContext();res.sendRedirect(req.getContextPath()+"/login");return;}
   if(session!=null){
    try{
     String fp=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(u.getPasswordHash().getBytes(StandardCharsets.UTF_8)));
     String previous=(String)session.getAttribute("PASSWORD_FINGERPRINT");
     if(previous!=null&&!MessageDigest.isEqual(previous.getBytes(StandardCharsets.UTF_8),fp.getBytes(StandardCharsets.UTF_8))){session.invalidate();SecurityContextHolder.clearContext();res.sendRedirect(req.getContextPath()+"/login");return;}
     session.setAttribute("PASSWORD_FINGERPRINT",fp);
    }catch(java.security.NoSuchAlgorithmException ex){throw new ServletException(ex);}
   }
  }
  chain.doFilter(req,res);
 }
}