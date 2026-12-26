package blog.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Column;
import org.springframework.data.relational.core.mapping.Table;

@Table("comments")
public record Comment(@Id @Column("id") Long id, @Column("comment_text") String text,
                      @Column("post_id") long postId) {}
