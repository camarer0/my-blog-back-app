package blog.service;

import blog.entity.Comment;
import blog.repository.PostRepository;
import blog.repository.CommentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class CommentService {
    private final CommentRepository comments;
    private final PostRepository posts;

    public CommentService(CommentRepository comments, PostRepository posts) {
        this.comments = comments;
        this.posts = posts;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public List<Comment> list(long postId) {
        if (!posts.exists(postId)) {
            throw PostService.missingPost(postId);
        }
        return comments.findAllByPostIdOrderById(postId);
    }

    public Comment get(long postId, long id) {
        return comments.findByIdAndPostId(id, postId)
                .orElseThrow(() -> new ResourceNotFoundException("Комментарий " + id + " не найден"));
    }

    @Transactional
    public Comment create(long postId, String text) {
        lockPost(postId);
        return comments.save(new Comment(null, text, postId));
    }

    @Transactional
    public Comment update(long postId, long id, String text) {
        lockPost(postId);
        Comment comment = get(postId, id);
        return comments.save(new Comment(comment.id(), text, postId));
    }

    @Transactional
    public void delete(long postId, long id) {
        lockPost(postId);
        comments.delete(get(postId, id));
    }

    private void lockPost(long postId) {
        if (!posts.lock(postId)) {
            throw PostService.missingPost(postId);
        }
    }
}
