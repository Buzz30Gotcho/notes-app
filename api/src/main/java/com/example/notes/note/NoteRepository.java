package com.example.notes.note;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NoteRepository extends JpaRepository<Note, String> {

    /** Une note précise, seulement si elle appartient à cet utilisateur. */
    Optional<Note> findByIdAndUserId(String id, String userId);

    /**
     * Notes d'un utilisateur, avec des filtres facultatifs : un filtre à null est ignoré
     * grâce au "(:filtre is null or ...)". Trop complexe pour un nom de méthode,
     * on écrit donc la requête nous-mêmes en JPQL (du SQL qui parle d'entités Java).
     * Le cast(... as LocalDate) est indispensable pour PostgreSQL : sans lui, il ne sait pas
     * deviner le type d'une date dans "? is null" ("could not determine data type of parameter").
     */
    @Query(
            """
            select n from Note n
            where n.user.id = :userId
              and (:status is null or n.status = :status)
              and (:categoryId is null or n.category.id = :categoryId)
              and (cast(:from as LocalDate) is null or n.date >= :from)
              and (cast(:to as LocalDate) is null or n.date <= :to)
            order by n.createdAt desc
            """)
    List<Note> search(
            @Param("userId") String userId,
            @Param("status") NoteStatus status,
            @Param("categoryId") String categoryId,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to);

    /**
     * Retire la catégorie de toutes les notes qui l'utilisent (avant de supprimer la catégorie).
     * Une seule requête UPDATE en base, au lieu de charger chaque note.
     */
    @Modifying
    @Query("update Note n set n.category = null where n.category.id = :categoryId")
    int detachCategory(@Param("categoryId") String categoryId);
}
