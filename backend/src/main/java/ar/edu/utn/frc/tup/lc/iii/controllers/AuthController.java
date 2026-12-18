package ar.edu.utn.frc.tup.lc.iii.controllers;

import ar.edu.utn.frc.tup.lc.iii.dtos.*;
import ar.edu.utn.frc.tup.lc.iii.entities.Usuario;
import ar.edu.utn.frc.tup.lc.iii.exceptions.ConflictoException;
import ar.edu.utn.frc.tup.lc.iii.repositories.UsuarioRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.*;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Value;
import ar.edu.utn.frc.tup.lc.iii.services.TokenCuentaService;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final AuthenticationManager authenticationManager;
    private final TokenCuentaService cuentaTokens;
    private final boolean requireVerification;
    private final SecurityContextRepository contexts = new HttpSessionSecurityContextRepository();

    public AuthController(UsuarioRepository usuarios, PasswordEncoder encoder, AuthenticationManager authenticationManager,
                          TokenCuentaService cuentaTokens,@Value("${app.auth.require-email-verification:false}") boolean requireVerification) {
        this.usuarios=usuarios; this.encoder=encoder; this.authenticationManager=authenticationManager;
        this.cuentaTokens=cuentaTokens;this.requireVerification=requireVerification;
    }

    @GetMapping("/csrf") public String csrf(CsrfToken token) { return token.getToken(); }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public UsuarioResponse register(@Valid @RequestBody RegistroRequest req, HttpServletRequest request, HttpServletResponse response) {
        String email=req.email().trim().toLowerCase();
        if (usuarios.existsByEmailIgnoreCase(email)) throw new ConflictoException("No se pudo crear la cuenta con esos datos.");
        Usuario u=new Usuario(); u.setNombre(req.nombre().trim().replaceAll("\\s+", " ")); u.setEmail(email);
        u.setPasswordHash(encoder.encode(req.password())); u.setTema("mikasa"); u.setEmailVerificado(!requireVerification);
        u=usuarios.save(u);
        if(requireVerification)cuentaTokens.enviarVerificacion(u); else authenticate(email, req.password(), request, response);
        return response(u);
    }

    @PostMapping("/login")
    public UsuarioResponse login(@Valid @RequestBody LoginRequest req, HttpServletRequest request, HttpServletResponse response) {
        String email=req.email().trim().toLowerCase();
        Authentication authentication;
        try { authentication=authenticationManager.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(email,req.password())); }
        catch (AuthenticationException ex) { throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Email o contraseña incorrectos."); }
        saveAuthentication(authentication,request,response);
        return usuarios.findByEmailIgnoreCase(email).map(AuthController::response).orElseThrow();
    }

    @GetMapping("/me") public UsuarioResponse me(Authentication auth) {
        if(auth==null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        return usuario(auth.getName());
    }

    @PostMapping("/logout") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(Authentication auth,HttpServletRequest request,HttpServletResponse response) {
        new SecurityContextLogoutHandler().logout(request,response,auth);
    }

    @PostMapping("/password/forgot") @ResponseStatus(HttpStatus.ACCEPTED)
    public void forgot(@Valid @RequestBody EmailRequest req){cuentaTokens.solicitarRecuperacion(req.email());}

    @PostMapping("/password/reset") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reset(@Valid @RequestBody TokenPasswordRequest req){cuentaTokens.resetear(req.token(),req.passwordNueva());}

    @PostMapping("/verify-email") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void verify(@Valid @RequestBody TokenRequest req){cuentaTokens.verificar(req.token());}

    @PostMapping("/verification/resend") @ResponseStatus(HttpStatus.ACCEPTED)
    public void resendVerification(@Valid @RequestBody EmailRequest req){usuarios.findByEmailIgnoreCase(req.email().trim().toLowerCase()).filter(u->!u.isEmailVerificado()).ifPresent(cuentaTokens::enviarVerificacion);}

    private void authenticate(String email,String password,HttpServletRequest req,HttpServletResponse res) {
        Authentication auth=authenticationManager.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(email,password));
        saveAuthentication(auth,req,res);
    }
    private void saveAuthentication(Authentication auth,HttpServletRequest req,HttpServletResponse res) {
        if(req.getSession(false)!=null)req.changeSessionId();
        SecurityContext context=SecurityContextHolder.createEmptyContext(); context.setAuthentication(auth);
        SecurityContextHolder.setContext(context); contexts.saveContext(context,req,res);
    }
    private UsuarioResponse usuario(String email) { return usuarios.findByEmailIgnoreCase(email).map(AuthController::response).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED)); }
    private static UsuarioResponse response(Usuario u) { return new UsuarioResponse(u.getId(),u.getNombre(),u.getEmail(),u.getTema(),u.isEmailVerificado()); }
}
