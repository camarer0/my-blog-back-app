package blog;

import blog.entity.PostSearch;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PostSearchTest {
    @Test
    @DisplayName("Объединяет слова заголовка и отдельно извлекает теги")
    void joinsTitleWordsAndKeepsTagsSeparate() {
        assertEquals(new PostSearch("Итоги недели", List.of("новости", "обзор")),
                PostSearch.parse("  Итоги #новости   недели #обзор #новости "));
        assertEquals(new PostSearch("", List.of()), PostSearch.parse("   "));
    }
}
