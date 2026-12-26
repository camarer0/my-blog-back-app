package blog.service;

import blog.entity.*;
import blog.repository.PostRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class PostService {
    private static final int PREVIEW_LENGTH = 128;
    private final PostRepository posts;

    public PostService(PostRepository posts) {
        this.posts = posts;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PostPage list(String search, int pageNumber, int pageSize) {
        if (pageNumber < 1 || pageSize < 1) {
            throw new IllegalArgumentException("Номер страницы и размер не должны быть отрицательными");
        }
        PostSearch query = PostSearch.parse(search);
        long total = posts.count(query);
        long lastPage = total == 0 ? 1 : (total - 1) / pageSize + 1;
        long offset = (long) (pageNumber - 1) * pageSize;
        var page = posts.findPage(query, offset, pageSize).stream().map(this::preview).toList();
        return new PostPage(page, pageNumber > 1, pageNumber < lastPage, lastPage);
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Post get(long id) {
        return posts.find(id).orElseThrow(() -> missingPost(id));
    }

    @Transactional
    public Post create(String title, String text, List<String> tags) {
        long id = posts.insert(title, text);
        posts.replaceTags(id, tags);
        return new Post(id, title, text, List.copyOf(tags), 0, 0);
    }

    @Transactional
    public Post update(long id, String title, String text, List<String> tags) {
        if (!posts.update(id, title, text)) {
            throw missingPost(id);
        }
        posts.replaceTags(id, tags);
        return get(id);
    }

    @Transactional
    public void delete(long id) {
        if (!posts.delete(id)) {
            throw missingPost(id);
        }
    }

    @Transactional
    public long like(long id) {
        if (!posts.incrementLikes(id)) {
            throw missingPost(id);
        }
        return posts.likes(id);
    }

    @Transactional
    public void updateImage(long id, PostImage image) {
        if (!posts.updateImage(id, image)) {
            throw missingPost(id);
        }
    }

    public PostImage image(long id) {
        return posts.findImage(id).orElseThrow(() -> new ResourceNotFoundException("Не найдено изображение поста"));
    }

    static ResourceNotFoundException missingPost(long id) {
        return new ResourceNotFoundException("Пост " + id + " не найден!");
    }

    private Post preview(Post post) {
        String text = post.text();
        if (text.codePointCount(0, text.length()) <= PREVIEW_LENGTH) {
            return post;
        }
        String preview = text.substring(0, text.offsetByCodePoints(0, PREVIEW_LENGTH)) + "…";
        return new Post(post.id(), post.title(), preview, post.tags(), post.likesCount(), post.commentsCount());
    }
}
