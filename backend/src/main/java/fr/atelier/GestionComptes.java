package fr.atelier;

import graphql.GraphQLError;
import graphql.schema.DataFetchingEnvironment;
import java.security.Principal;
import java.util.List;
import org.springframework.graphql.data.method.annotation.*;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.stereotype.Controller;

@Controller
class GestionComptes {
    private final CompteService service;

    GestionComptes(CompteService service) {
        this.service = service;
    }

    @QueryMapping
    List<Profil> comptes() {
        return service.lister();
    }

    @MutationMapping
    Profil creerCompte(@Argument CompteService.Saisie saisie) {
        return service.creer(saisie);
    }

    @MutationMapping
    Profil modifierCompte(@Argument String id, @Argument CompteService.Saisie saisie, Principal acteur) {
        return service.modifier(Long.parseLong(id), Long.parseLong(acteur.getName()), saisie);
    }

    @MutationMapping
    boolean supprimerCompte(@Argument String id, Principal acteur) {
        return service.supprimer(Long.parseLong(id), Long.parseLong(acteur.getName()));
    }

    @GraphQlExceptionHandler
    GraphQLError erreur(IllegalArgumentException erreur, DataFetchingEnvironment env) {
        return GraphQLError.newError().message(erreur instanceof NumberFormatException ? "Identifiant invalide." : erreur.getMessage())
                .errorType(ErrorType.BAD_REQUEST).path(env.getExecutionStepInfo().getPath()).build();
    }
}
