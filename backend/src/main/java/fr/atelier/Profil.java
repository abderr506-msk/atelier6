package fr.atelier;

public record Profil(Long id, String nom, String email, Role role) {
    static Profil de(Compte compte) {
        return new Profil(compte.id, compte.nom, compte.email, compte.role);
    }
}
