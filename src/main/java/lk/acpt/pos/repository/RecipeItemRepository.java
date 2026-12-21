package lk.acpt.pos.repository;

import lk.acpt.pos.entity.RecipeItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RecipeItemRepository extends JpaRepository<RecipeItem, Long> {
    List<RecipeItem> findByMenuItemId(Long menuItemId);
}
