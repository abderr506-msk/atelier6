package fr.atelier;

import jakarta.persistence.*;

@Entity
@Table(name = "comptes")
public class Compte {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    @Column(nullable = false, length = 100)
    String nom;

    @Column(nullable = false, unique = true, length = 150)
    String email;

    @Column(nullable = false, length = 60)
    String motDePasseHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    Role role;

    protected Compte() {}
}
