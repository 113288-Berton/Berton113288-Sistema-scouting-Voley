package ar.edu.utn.frc.tup.lc.iii.services;

import ar.edu.utn.frc.tup.lc.iii.entities.Usuario;
import ar.edu.utn.frc.tup.lc.iii.repositories.UsuarioRepository;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

@Component
public class UsuarioActual {
    private final UsuarioRepository usuarios;
    public UsuarioActual(UsuarioRepository usuarios){this.usuarios=usuarios;}
    public Usuario get(){
        var auth=SecurityContextHolder.getContext().getAuthentication();
        if(auth==null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getName()))throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        return usuarios.findByEmailIgnoreCase(auth.getName()).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
    public Long id(){return get().getId();}
}
