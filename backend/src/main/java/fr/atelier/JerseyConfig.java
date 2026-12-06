package fr.atelier;

import jakarta.ws.rs.ApplicationPath;
import org.glassfish.jersey.server.ResourceConfig;
import org.springframework.stereotype.Component;

@Component
@ApplicationPath("/api")
class JerseyConfig extends ResourceConfig {
    JerseyConfig() {
        register(ProfilResource.class);
    }
}
