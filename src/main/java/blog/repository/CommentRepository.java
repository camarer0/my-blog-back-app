package blog.repository;

import blog.entity.Comment;
import org.springframework.data.repository.CrudRepository;

import java.util.List;
import java.util.Optional;

public interface CommentRepository extends CrudRepository<Comment, Long> {
    List<Comment> findAllByPostIdOrderById(long postId);

    Optional<Comment> findByIdAndPostId(long id, long postId);
}
