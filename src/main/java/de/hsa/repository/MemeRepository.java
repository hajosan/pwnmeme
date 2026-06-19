package de.hsa.repository;

import de.hsa.model.Meme;
import de.hsa.model.User;

import org.springframework.data.jpa.repository.JpaRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

public interface MemeRepository extends JpaRepository<Meme, Long>{
    List<Meme> findByCreator(User creator);
    @Query("SELECT m FROM Meme m WHERE " + "m.title LIKE CONCAT('%', :searchTerm, '%') OR " + "m.overlayText LIKE CONCAT('%', :searchTerm, '%')") List<Meme> searchMemes(@Param("searchTerm")String searchTerm);
}



