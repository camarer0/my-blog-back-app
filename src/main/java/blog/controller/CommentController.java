package blog.controller;

import blog.entity.Comment;
import blog.service.CommentService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping("/api/posts/{postId}/comments")
public class CommentController {
    private final CommentService comments;

    public CommentController(CommentService comments) {
        this.comments = comments;
    }

    @GetMapping
    public List<Comment> list(@PathVariable("postId") long postId) {
        return comments.list(postId);
    }

    @GetMapping("/{id}")
    public Comment get(@PathVariable("postId") long postId, @PathVariable("id") long id) {
        return comments.get(postId, id);
    }

    @PostMapping
    public Comment create(@PathVariable("postId") long postId, @RequestBody CommentRequest request) {
        request.checkPostId(postId);
        return comments.create(postId, request.text());
    }

    @PutMapping("/{id}")
    public Comment update(@PathVariable("postId") long postId, @PathVariable("id") long id,
                          @RequestBody CommentRequest request) {
        request.checkPostId(postId);
        if (!Objects.equals(request.id(), id)) {
            throw new IllegalArgumentException("Найдено несоответсвие id");
        }
        return comments.update(postId, id, request.text());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("postId") long postId, @PathVariable("id") long id) {
        comments.delete(postId, id);
        return ResponseEntity.ok().build();
    }

    public record CommentRequest(Long id, String text, Long postId) {
        public CommentRequest {
            if (text == null || postId == null) {
                throw new IllegalArgumentException("Содержание и id комментария обязательны для заполнения");
            }
        }

        void checkPostId(long pathPostId) {
            if (postId != pathPostId) {
                throw new IllegalArgumentException("Найдено несоответствие id");
            }
        }
    }
}