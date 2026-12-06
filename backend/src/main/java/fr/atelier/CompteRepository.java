package fr.atelier;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

interface CompteRepository extends JpaRepository<Compte, Long> {
    Optional<Compte> findByEmail(String email);
}
