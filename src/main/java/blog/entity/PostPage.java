package blog.entity;

import java.util.List;

public record PostPage(List<Post> posts, boolean hasPrev, boolean hasNext, long lastPage) {}
