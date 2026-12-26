package blog;

import blog.entity.PostSearch;
import blog.repository.CommentRepository;
import blog.repository.PostRepository;
import blog.service.CommentService;
import blog.service.PostService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PersistenceTest extends BaseBlogTest {
    @Autowired
    PostService posts;
    @Autowired
    CommentService comments;
    @Autowired
    PostRepository postRepo;
    @Autowired
    CommentRepository commentRepo;

    @Test
    @DisplayName("Фильтрует посты по подстроке заголовка и всем тегам до пагинации")
    void filtersByLiteralTitleAndAllTagsBeforePaging() {
        long older = posts.create("Релиз 21 100%", "Первый пост", List.of("обзор", "новости")).id();
        posts.create("Релиз 21 100%", "Второй пост", List.of("обзор"));
        posts.create("Релиз 21 1000", "Третий пост", List.of("обзор", "новости"));
        long newer = posts.create("Релиз 21 100%", "Четвёртый пост", List.of("новости", "обзор")).id();
        var search = PostSearch.parse("релиз #обзор 21 100% #новости");
        assertEquals(2, postRepo.count(search));
        assertEquals(newer, postRepo.findPage(search, 0, 1).getFirst().id());

        var first = posts.list("релиз #обзор 21 100% #новости", 1, 1);
        assertEquals(2, first.lastPage());
        assertTrue(first.hasNext());
        assertFalse(first.hasPrev());

        var second = posts.list("релиз #обзор 21 100% #новости", 2, 1);
        assertEquals(older, second.posts().getFirst().id());
        assertTrue(second.hasPrev());
        assertFalse(second.hasNext());
    }

    @Test
    @DisplayName("Сохраняет счётчики при редактировании и удаляет связи вместе с постом")
    void keepsCountersWhenEditingAndCascadesWhenDeleting() {
        long id = posts.create("Итоги недели", "Исходный текст", List.of("черновик")).id();
        long otherId = posts.create("Другой пост", "", List.of()).id();
        long commentId = comments.create(id, "Хорошая новость").id();
        assertThrows(RuntimeException.class, () -> comments.get(otherId, commentId));
        assertEquals(1, posts.like(id));
        assertEquals(2, posts.like(id));
        var updated = posts.update(id, "Итоги месяца", "Обновлённый текст", List.of("итоги"));
        assertEquals(List.of("итоги"), updated.tags());
        assertEquals(2, updated.likesCount());
        assertEquals(1, updated.commentsCount());

        posts.delete(id);
        assertFalse(postRepo.exists(id));
        assertFalse(commentRepo.existsById(commentId));
        assertEquals(0, postRepo.count(PostSearch.parse("#итоги")));
    }

    @Test
    @DisplayName("Хранит полный Markdown и обрезает только анонс в ленте")
    void preservesFullMarkdownAndTruncatesOnlyPreviews() {
        String body = "@".repeat(129);
        long id = posts.create("Собака", body, List.of()).id();
        assertEquals(body, posts.get(id).text());
        assertEquals("@".repeat(128) + "…", posts.list("Собака", 1, 5).posts().getFirst().text());
    }
}
