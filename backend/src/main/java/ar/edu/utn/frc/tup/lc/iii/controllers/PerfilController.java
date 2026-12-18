package ar.edu.utn.frc.tup.lc.iii.controllers;

import ar.edu.utn.frc.tup.lc.iii.dtos.*;
import ar.edu.utn.frc.tup.lc.iii.entities.Usuario;
import ar.edu.utn.frc.tup.lc.iii.exceptions.ConflictoException;
import ar.edu.utn.frc.tup.lc.iii.repositories.UsuarioRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController @RequestMapping("/api/profile")
public class PerfilController {
    private final UsuarioRepository usuarios; private final PasswordEncoder encoder;
    public PerfilController(UsuarioRepository usuarios,PasswordEncoder encoder){this.usuarios=usuarios;this.encoder=encoder;}
    @GetMapping public UsuarioResponse get(Authentication auth){return response(find(auth));}
    @PutMapping public UsuarioResponse update(Authentication auth,@Valid @RequestBody PerfilRequest req,HttpServletRequest request,HttpServletResponse response){
        Usuario u=find(auth); String email=req.email().trim().toLowerCase();
        usuarios.findByEmailIgnoreCase(email).filter(other->!other.getId().equals(u.getId())).ifPresent(other->{throw new ConflictoException("No se pudo actualizar el perfil con esos datos.");});
        if(!java.util.Set.of("mikasa","molten","usa","cev").contains(req.tema()))throw new ConflictoException("La paleta seleccionada no es válida.");
        u.setNombre(req.nombre().trim().replaceAll("\\s+"," "));u.setEmail(email);u.setTema(req.tema());Usuario guardado=usuarios.save(u);
        var updatedAuth=new UsernamePasswordAuthenticationToken(email,auth.getCredentials(),auth.getAuthorities());
        var context=SecurityContextHolder.createEmptyContext();context.setAuthentication(updatedAuth);SecurityContextHolder.setContext(context);
        new HttpSessionSecurityContextRepository().saveContext(context,request,response);
        return response(guardado);
    }
    @PutMapping("/password") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void password(Authentication auth,@Valid @RequestBody CambiarPasswordRequest req){Usuario u=find(auth);if(!encoder.matches(req.passwordActual(),u.getPasswordHash()))throw new ConflictoException("La contraseña actual no es correcta.");u.setPasswordHash(encoder.encode(req.passwordNueva()));usuarios.save(u);}
    private Usuario find(Authentication auth){if(auth==null)throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);return usuarios.findByEmailIgnoreCase(auth.getName()).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED));}
    private UsuarioResponse response(Usuario u){return new UsuarioResponse(u.getId(),u.getNombre(),u.getEmail(),u.getTema(),u.isEmailVerificado());}
}
