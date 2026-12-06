package fr.atelier;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class CompteService implements ApplicationRunner {
    record Saisie(String nom, String email, String motDePasse, Role role) {}

    private final CompteRepository comptes;
    private final PasswordEncoder encodeur;
    private final String motDePasseAdmin;
    private final String motDePasseMembre;

    CompteService(CompteRepository comptes, PasswordEncoder encodeur,
                  @Value("${DEMO_ADMIN_PASSWORD}") String motDePasseAdmin,
                  @Value("${DEMO_MEMBER_PASSWORD}") String motDePasseMembre) {
        this.comptes = comptes;
        this.encodeur = encodeur;
        this.motDePasseAdmin = motDePasseAdmin;
        this.motDePasseMembre = motDePasseMembre;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (comptes.count() == 0) {
            enregistrer(new Compte(), new Saisie("Administrateur", "admin@atelier.test", motDePasseAdmin, Role.ADMIN));
            enregistrer(new Compte(), new Saisie("Membre", "membre@atelier.test", motDePasseMembre, Role.MEMBRE));
        }
    }

    Profil connecter(String email, String motDePasse) {
        if (email == null || motDePasse == null || tailleMotDePasse(motDePasse) > 72) return null;
        return comptes.findByEmail(normaliser(email))
                .filter(compte -> encodeur.matches(motDePasse, compte.motDePasseHash))
                .map(Profil::de).orElse(null);
    }

    Profil profil(long id) {
        return comptes.findById(id).map(Profil::de).orElse(null);
    }

    List<Profil> lister() {
        return comptes.findAll(Sort.by("id")).stream().map(Profil::de).toList();
    }

    @Transactional
    public Profil creer(Saisie saisie) {
        return enregistrer(new Compte(), saisie);
    }

    @Transactional
    public Profil modifier(long id, long acteur, Saisie saisie) {
        if (id == acteur && saisie.role() != Role.ADMIN) {
            throw new IllegalArgumentException("Tu dois conserver ton rôle administrateur.");
        }
        return enregistrer(trouver(id), saisie);
    }

    @Transactional
    public boolean supprimer(long id, long acteur) {
        if (id == acteur) throw new IllegalArgumentException("Tu ne peux pas supprimer ton propre compte.");
        comptes.delete(trouver(id));
        return true;
    }

    private Compte trouver(long id) {
        return comptes.findById(id).orElseThrow(() -> new IllegalArgumentException("Compte introuvable."));
    }

    private Profil enregistrer(Compte compte, Saisie saisie) {
        String nom = saisie.nom().strip();
        String email = normaliser(saisie.email());
        if (nom.isEmpty() || nom.length() > 100) throw new IllegalArgumentException("Nom invalide.");
        if (email.length() > 150 || !email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            throw new IllegalArgumentException("Adresse e-mail invalide.");
        }
        String motDePasse = saisie.motDePasse();
        if (compte.id == null || motDePasse != null && !motDePasse.isEmpty()) {
            if (motDePasse == null || motDePasse.isBlank() || motDePasse.length() < 8 || tailleMotDePasse(motDePasse) > 72) {
                throw new IllegalArgumentException("Le mot de passe doit contenir au moins 8 caractères et au plus 72 octets.");
            }
            compte.motDePasseHash = encodeur.encode(motDePasse);
        }
        compte.nom = nom;
        compte.email = email;
        compte.role = saisie.role();
        try {
            return Profil.de(comptes.saveAndFlush(compte));
        } catch (DataIntegrityViolationException erreur) {
            throw new IllegalArgumentException("Cette adresse e-mail est déjà utilisée.", erreur);
        }
    }

    private static String normaliser(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    private static int tailleMotDePasse(String motDePasse) {
        return motDePasse.getBytes(StandardCharsets.UTF_8).length;
    }
}
