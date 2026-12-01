package fr.bookstore.catalog_service.category;

import fr.bookstore.catalog_service.category.dto.*;
import fr.bookstore.catalog_service.category.exception.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class CategoryServiceTest {

    @Mock CategoryRepository categoryRepository;

    CategoryService categoryService;

    @BeforeEach
    void setUp() {

        CategoryMapper mapper = new CategoryMapperImpl();
        categoryService = new CategoryService(categoryRepository, mapper);
    }

    private static CategoryRequest validCreateRequest() {

        return new CategoryRequest("roman");
    }

    @Nested
    @DisplayName("create")
    class Create {

        @Test
        @DisplayName("Création d'une catégorie.")
        void createCategory() {

            when(categoryRepository.save(any(Category.class))).thenAnswer(inv -> inv.getArgument(0));

            CategoryResponse response = categoryService.create(validCreateRequest());

            assertThat(response.name()).isEqualTo("roman");
        }

        @Test
        @DisplayName("Lève CategoryNameAlreadyExistsException si elle existe déjà.")
        void rejectsDuplicateName() {

            when(categoryRepository.existsByNameIgnoreCase("roman")).thenReturn(true);

            assertThatThrownBy(() -> categoryService.create(validCreateRequest()))
                    .isInstanceOf(CategoryNameAlreadyExistsException.class)
                    .hasMessageContaining("roman");

            verify(categoryRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("get")
    class Get {

        @Test
        @DisplayName("Lève CategoryNotFoundException si l'id n'existe pas.")
        void throwsWhenMissing() {

            when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> categoryService.get(99L))
                    .isInstanceOf(CategoryNotFoundException.class)
                    .hasMessageContaining("99");
        }
    }

    @Nested
    @DisplayName("update")
    class Update {

        @Test
        @DisplayName("Modifie l'entité existante sans appeler save().")
        void updatesExistingEntity() {

            Category existing = new Category();
            existing.setName("roman");
            when(categoryRepository.findById(42L)).thenReturn(Optional.of(existing));

            CategoryRequest request = new CategoryRequest("essai");

            CategoryResponse response = categoryService.update(42L, request);

            assertThat(response.name()).isEqualTo("essai");
            verify(categoryRepository, never()).save(any());
        }

        @Test
        @DisplayName("Lève CategoryNotFoundException si l'id n'existe pas.")
        void throwsWhenMissing() {

            when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

            CategoryRequest request = new CategoryRequest("essai");

            assertThatThrownBy(() -> categoryService.update(99L, request))
                    .isInstanceOf(CategoryNotFoundException.class)
                    .hasMessageContaining("99");
        }

        @Test
        @DisplayName("Lève CategoryNameAlreadyExistsException si le nom existe déjà.")
        void throwsWhenAlreadyExists() {

            Category existing = new Category();
            existing.setName("roman");
            when(categoryRepository.findById(99L)).thenReturn(Optional.of(existing));

            CategoryRequest request = new CategoryRequest("essai");

            when(categoryRepository.existsByNameIgnoreCaseAndIdNot("essai", 99L)).thenReturn(true);

            assertThatThrownBy(() -> categoryService.update(99L, request))
                    .isInstanceOf(CategoryNameAlreadyExistsException.class)
                    .hasMessageContaining("essai");
        }

        @Test
        @DisplayName("Accepte de conserver son propre nom (ou d'en changer la casse).")
        void acceptsOwnName() {
            Category existing = new Category();
            existing.setName("roman");
            when(categoryRepository.findById(99L)).thenReturn(Optional.of(existing));
            when(categoryRepository.existsByNameIgnoreCaseAndIdNot("Roman", 99L)).thenReturn(false);

            CategoryResponse response = categoryService.update(99L, new CategoryRequest("Roman"));

            assertThat(response.name()).isEqualTo("Roman");
        }
    }

    @Nested
    @DisplayName("delete")
    class Delete {

        @Test
        @DisplayName("Supprime la catégorie.")
        void deleteExistingEntity() {
            Category existing = new Category();
            existing.setName("roman");
            when(categoryRepository.findById(99L)).thenReturn(Optional.of(existing));

            categoryService.delete(99L);

            verify(categoryRepository).delete(existing);
        }

        @Test
        @DisplayName("Lève AuthorInUseException si l'auteur a des livres en ventes.")
        void throwsWhenInUse() {

            Category inUse = new Category();
            inUse.setName("roman");
            when(categoryRepository.findById(42L)).thenReturn(Optional.of(inUse));
            when(categoryRepository.countBooksByCategoryId(42L)).thenReturn(3L);

            assertThatThrownBy(() -> categoryService.delete(42L))
                    .isInstanceOf(CategoryInUseException.class)
                    .hasMessageContaining("42")
                    .hasMessageContaining("3");

            verify(categoryRepository, never()).delete(any());
        }
    }
}
