package ar.edu.utn.frc.tup.lc.iii.services;

import ar.edu.utn.frc.tup.lc.iii.entities.TokenCuenta;
import ar.edu.utn.frc.tup.lc.iii.entities.Usuario;
import ar.edu.utn.frc.tup.lc.iii.exceptions.ConflictoException;
import ar.edu.utn.frc.tup.lc.iii.repositories.TokenCuentaRepository;
import ar.edu.utn.frc.tup.lc.iii.repositories.UsuarioRepository;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

@Service
public class TokenCuentaService {
    private final TokenCuentaRepository tokens; private final UsuarioRepository usuarios; private final PasswordEncoder encoder;
    private final ObjectProvider<JavaMailSender> mailSender; private final boolean mailEnabled; private final String from; private final String frontendUrl;
    private final SecureRandom random=new SecureRandom();
    public TokenCuentaService(TokenCuentaRepository tokens,UsuarioRepository usuarios,PasswordEncoder encoder,ObjectProvider<JavaMailSender> mailSender,
                              @Value("${app.mail.enabled:false}") boolean mailEnabled,@Value("${app.mail.from:no-reply@scouting.local}") String from,
                              @Value("${app.frontend-url:http://localhost:4200}") String frontendUrl){
        this.tokens=tokens;this.usuarios=usuarios;this.encoder=encoder;this.mailSender=mailSender;this.mailEnabled=mailEnabled;this.from=from;this.frontendUrl=frontendUrl;
    }
    @Transactional public void enviarVerificacion(Usuario usuario){emitir(usuario,"VERIFICACION",Duration.ofHours(24),"Verificá tu cuenta","?verify=");}
    @Transactional public void solicitarRecuperacion(String email){if(!mailEnabled||mailSender.getIfAvailable()==null)throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"El envío de correo no está configurado.");usuarios.findByEmailIgnoreCase(email.trim().toLowerCase()).ifPresent(u->emitir(u,"RECUPERACION",Duration.ofMinutes(30),"Restablecé tu contraseña","?reset="));}
    private void emitir(Usuario user,String type,Duration ttl,String subject,String query){
        if(!mailEnabled||mailSender.getIfAvailable()==null)throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"El envío de correo no está configurado.");
        tokens.deleteByUsuarioIdAndTipo(user.getId(),type);
        byte[] raw=new byte[32];random.nextBytes(raw);String token=Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
        TokenCuenta row=new TokenCuenta();row.setUsuario(user);row.setTipo(type);row.setTokenHash(hash(token));row.setExpiraEn(Instant.now().plus(ttl));tokens.save(row);
        SimpleMailMessage mail=new SimpleMailMessage();mail.setFrom(from);mail.setTo(user.getEmail());mail.setSubject(subject);
        mail.setText("Hola "+user.getNombre()+",\n\nAbrí este enlace para continuar: "+frontendUrl+query+token+"\n\nEl enlace vence en "+ttl.toMinutes()+" minutos. Si no solicitaste este correo, podés ignorarlo.");
        mailSender.getObject().send(mail);
    }
    @Transactional public void verificar(String raw){TokenCuenta token=validar(raw,"VERIFICACION");Usuario user=token.getUsuario();user.setEmailVerificado(true);usuarios.save(user);token.setUsadoEn(Instant.now());tokens.save(token);}
    @Transactional public void resetear(String raw,String password){TokenCuenta token=validar(raw,"RECUPERACION");Usuario user=token.getUsuario();user.setPasswordHash(encoder.encode(password));usuarios.save(user);token.setUsadoEn(Instant.now());tokens.save(token);}
    private TokenCuenta validar(String raw,String type){if(raw==null||raw.isBlank())throw new ConflictoException("El enlace es inválido o venció.");TokenCuenta token=tokens.findByTokenHashAndTipoAndUsadoEnIsNull(hash(raw),type).filter(t->t.getExpiraEn().isAfter(Instant.now())).orElseThrow(()->new ConflictoException("El enlace es inválido o venció."));return token;}
    private String hash(String token){try{return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));}catch(Exception e){throw new IllegalStateException(e);}}
}
