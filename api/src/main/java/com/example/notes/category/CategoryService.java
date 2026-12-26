package com.example.notes.category;

import com.example.notes.auth.InvalidCredentialsException;
import com.example.notes.auth.User;
import com.example.notes.auth.UserRepository;
import com.example.notes.category.dto.CategoryRequest;
import com.example.notes.category.dto.CategoryResponse;
import com.example.notes.common.NotFoundException;
import com.example.notes.note.NoteRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Logique métier des catégories. Chaque catégorie appartient à un utilisateur :
 * on ne lit, ne crée, ne modifie et ne supprime QUE les catégories de l'utilisateur connecté
 * (userId du token). La catégorie d'un autre utilisateur est traitée comme inexistante -> 404.
 */
@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final NoteRepository noteRepository;

    public CategoryService(
            CategoryRepository categoryRepository, UserRepository userRepository, NoteRepository noteRepository) {
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.noteRepository = noteRepository;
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
        User owner = userRepository.findById(userId).orElseThrow(() -> new InvalidCredentialsException());

        Category category = new Category(
                UUID.randomUUID().toString(), request.color(), request.name().trim(), owner);
        categoryRepository.save(category);
        return toResponse(category);
    }

    /** PUT /categories/{id} : remplace le nom et la couleur (couleur absente = plus de couleur). */
    public CategoryResponse update(String userId, String categoryId, CategoryRequest request) {
        Category category = findOwnedCategory(userId, categoryId);
        category.setName(request.name().trim());
        category.setColor(request.color());
        return toResponse(categoryRepository.save(category));
    }

    /**
     * DELETE /categories/{id} : les notes de la catégorie sont gardées, sans catégorie.
     * {@code @Transactional} : les deux étapes réussissent ensemble ou pas du tout.
     */
    @Transactional
    public void delete(String userId, String categoryId) {
        Category category = findOwnedCategory(userId, categoryId);
        noteRepository.detachCategory(category.getId());
        categoryRepository.delete(category);
    }

    private Category findOwnedCategory(String userId, String categoryId) {
        return categoryRepository
                .findByIdAndUserId(categoryId, userId)
                .orElseThrow(() -> new NotFoundException("Catégorie introuvable"));
    }

    /** Transforme l'entité (base de données) en DTO (réponse JSON). */
    private CategoryResponse toResponse(Category category) {
        return new CategoryResponse(category.getId(), category.getName(), category.getColor());
    }
}
