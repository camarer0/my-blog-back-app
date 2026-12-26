package blog.repository;

import blog.entity.Post;
import blog.entity.PostImage;
import blog.entity.PostSearch;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import java.util.*;

@Repository
public class PostRepository {
    private static final String SELECT_POSTS = """
            SELECT p.id, p.title, p.body, p.likes_count,
                   (SELECT COUNT(*) FROM comments c WHERE c.post_id = p.id) AS comments_count
            FROM posts p
            """;

    private static final RowMapper<Post> POST_ROW = (rs, row) -> new Post(
            rs.getLong("id"), rs.getString("title"), rs.getString("body"), List.of(),
            rs.getLong("likes_count"), rs.getLong("comments_count"));

    private final JdbcClient jdbc;

    public PostRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public long count(PostSearch search) {
        var filter = filter(search);
        return jdbc.sql("SELECT COUNT(*) FROM posts p " + filter.sql())
                .params(filter.params()).query(Long.class).single();
    }

    public List<Post> findPage(PostSearch search, long offset, int limit) {
        var filter = filter(search);
        var posts = jdbc.sql(SELECT_POSTS + filter.sql() + " ORDER BY p.id DESC LIMIT :limit OFFSET :offset")
                .params(filter.params()).param("limit", limit).param("offset", offset)
                .query(POST_ROW).list();
        return attachTags(posts);
    }

    public Optional<Post> find(long id) {
        var posts = jdbc.sql(SELECT_POSTS + " WHERE p.id = :id")
                .param("id", id).query(POST_ROW).list();
        return attachTags(posts).stream().findFirst();
    }

    public boolean exists(long id) {
        return jdbc.sql("SELECT id FROM posts WHERE id = :id")
                .param("id", id).query(Long.class).optional().isPresent();
    }

    public boolean lock(long id) {
        return jdbc.sql("SELECT id FROM posts WHERE id = :id FOR UPDATE")
                .param("id", id).query(Long.class).optional().isPresent();
    }

    public long insert(String title, String text) {
        var key = new GeneratedKeyHolder();
        jdbc.sql("INSERT INTO posts (title, body) VALUES (:title, :body)")
                .param("title", title).param("body", text).update(key, "id");
        return key.getKey().longValue();
    }

    public boolean update(long id, String title, String text) {
        return jdbc.sql("UPDATE posts SET title = :title, body = :body WHERE id = :id")
                .param("title", title).param("body", text).param("id", id).update() == 1;
    }

    public void replaceTags(long id, List<String> tags) {
        jdbc.sql("DELETE FROM post_tags WHERE post_id = :id").param("id", id).update();
        for (int index = 0; index < tags.size(); index++) {
            jdbc.sql("INSERT INTO post_tags (post_id, tag_order, tag) VALUES (:id, :position, :tag)")
                    .param("id", id).param("position", index).param("tag", tags.get(index)).update();
        }
    }

    public boolean delete(long id) {
        return jdbc.sql("DELETE FROM posts WHERE id = :id").param("id", id).update() == 1;
    }

    public boolean incrementLikes(long id) {
        return jdbc.sql("UPDATE posts SET likes_count = likes_count + 1 WHERE id = :id")
                .param("id", id).update() == 1;
    }

    public long likes(long id) {
        return jdbc.sql("SELECT likes_count FROM posts WHERE id = :id")
                .param("id", id).query(Long.class).single();
    }

    public boolean updateImage(long id, PostImage image) {
        return jdbc.sql("UPDATE posts SET image = :image, image_type = :type WHERE id = :id")
                .param("image", image.bytes()).param("type", image.contentType()).param("id", id)
                .update() == 1;
    }

    public Optional<PostImage> findImage(long id) {
        return jdbc.sql("SELECT image, image_type FROM posts WHERE id = :id AND image IS NOT NULL")
                .param("id", id)
                .query((rs, row) -> new PostImage(rs.getBytes("image"), rs.getString("image_type")))
                .optional();
    }

    private List<Post> attachTags(List<Post> posts) {
        if (posts.isEmpty()) {
            return posts;
        }
        var tagsByPost = new HashMap<Long, List<String>>();
        jdbc.sql("SELECT post_id, tag FROM post_tags WHERE post_id IN (:ids) ORDER BY post_id, tag_order")
                .param("ids", posts.stream().map(Post::id).toList())
                .query((rs, row) -> Map.entry(rs.getLong("post_id"), rs.getString("tag")))
                .list().forEach(entry -> tagsByPost.computeIfAbsent(entry.getKey(), id -> new ArrayList<>())
                        .add(entry.getValue()));
        return posts.stream().map(post -> new Post(post.id(), post.title(), post.text(),
                List.copyOf(tagsByPost.getOrDefault(post.id(), List.of())),
                post.likesCount(), post.commentsCount())).toList();
    }

    private Filter filter(PostSearch search) {
        var sql = new StringBuilder(" WHERE 1 = 1");
        var params = new HashMap<String, Object>();
        if (!search.title().isEmpty()) {
            sql.append(" AND POSITION(LOWER(:title) IN LOWER(p.title)) > 0");
            params.put("title", search.title());
        }
        for (int index = 0; index < search.tags().size(); index++) {
            String name = "tag" + index;
            sql.append(" AND EXISTS (SELECT 1 FROM post_tags t WHERE t.post_id = p.id AND t.tag = :")
                    .append(name).append(")");
            params.put(name, search.tags().get(index));
        }
        return new Filter(sql.toString(), params);
    }

    private record Filter(String sql, Map<String, Object> params) {}
}
