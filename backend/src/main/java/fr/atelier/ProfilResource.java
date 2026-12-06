package fr.atelier;

import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.Map;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.stereotype.Component;

@Component
@Path("/")
@Produces(MediaType.APPLICATION_JSON)
public class ProfilResource {
    public record Connexion(String email, String motDePasse) {}

    private final CompteService comptes;
    private final JwtEncoder jwt;

    ProfilResource(CompteService comptes, JwtEncoder jwt) {
        this.comptes = comptes;
        this.jwt = jwt;
    }

    @POST
    @Path("connexion")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response connecter(Connexion saisie) {
        Profil profil = saisie == null ? null : comptes.connecter(saisie.email(), saisie.motDePasse());
        if (profil == null) {
            return Response.status(401).entity(Map.of("message", "Identifiants incorrects.")).build();
        }
        return Response.ok(Map.of("jeton", Securite.jeton(jwt, profil.id()), "profil", profil))
                .header("Cache-Control", "no-store").build();
    }

    @GET
    @Path("profil")
    public Response profil() {
        long id = Long.parseLong(SecurityContextHolder.getContext().getAuthentication().getName());
        Profil profil = comptes.profil(id);
        if (profil == null) return Response.status(401).build();
        return Response.ok(profil).header("Cache-Control", "no-store").build();
    }
}
