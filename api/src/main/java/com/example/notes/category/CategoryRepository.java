package com.example.notes.category;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, String> {
    List<Category> findByUserId(String userId);

    /** Une catégorie précise, seulement si elle appartient à cet utilisateur. */
    Optional<Category> findByIdAndUserId(String id, String userId);
}
