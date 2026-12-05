package com.example.notes.category;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.example.notes.auth.InvalidCredentialsException;
import com.example.notes.auth.User;
import com.example.notes.auth.UserRepository;
import com.example.notes.category.dto.CategoryRequest;
import com.example.notes.category.dto.CategoryResponse;

/**
 * Logique métier des catégories. Chaque catégorie appartient à un utilisateur :
 * on ne lit et on ne crée QUE les catégories de l'utilisateur connecté (userId du token).
 */
@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;

    public CategoryService(CategoryRepository categoryRepository, UserRepository userRepository) {
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
    }

    /** Liste les catégories de l'utilisateur connecté. */
    public List<CategoryResponse> list(String userId) {
        return categoryRepository.findByUserId(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    /** Crée une catégorie pour l'utilisateur connecté. */
    public CategoryResponse create(String userId, CategoryRequest request) {
        // Le propriétaire vient du token, jamais du corps de la requête.
        User owner = userRepository.findById(userId)
                .orElseThrow(() -> new InvalidCredentialsException());

        Category category = new Category(
                UUID.randomUUID().toString(),
                request.color(),
                request.name().trim(),
                owner);
        categoryRepository.save(category);
        return toResponse(category);
    }

    /** Transforme l'entité (base de données) en DTO (réponse JSON). */
    private CategoryResponse toResponse(Category category) {
        return new CategoryResponse(category.getId(), category.getName(), category.getColor());
    }
}
