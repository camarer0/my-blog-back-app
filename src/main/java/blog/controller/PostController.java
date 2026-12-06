package blog.controller;

import blog.entity.Post;
import blog.entity.PostImage;
import blog.entity.PostPage;
import blog.service.PostService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@RestController
@RequestMapping("/api/posts")
public class PostController {
    private static final Set<String> IMAGE_TYPES = Set.of(
            "image/jpeg", "image/png", "image/gif", "image/webp", "image/avif", "image/bmp",
            "image/x-icon", "image/vnd.microsoft.icon", "image/tiff");

    private final PostService posts;

    public PostController(PostService posts) {
        this.posts = posts;
    }

    @GetMapping
    public PostPage list(@RequestParam("search") String search,
                         @RequestParam("pageNumber") int pageNumber,
                         @RequestParam("pageSize") int pageSize) {
        return posts.list(search, pageNumber, pageSize);
    }

    @PostMapping("/{id}")
    public Post get(@PathVariable("id") long id) {
        return posts.get(id);
    }

    @PostMapping
    public Post create(@RequestBody PostRequest request) {
        return posts.create(request.title(), request.text(), request.tags());
    }

    @PutMapping("/{id}")
    public Post update(@PathVariable("id") long id, @RequestBody PostRequest request) {
        if (!Objects.equals(request.id(), id)) {
            throw new IllegalArgumentException("Найдено не соответствие поля id");
        }
        return posts.update(id, request.title(), request.text(), request.tags());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable("id") long id) {
        posts.delete(id);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/likes")
    public long like(@PathVariable("id") long id) {
        return posts.like(id);
    }

    @PutMapping(path = "/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Void> updateImage(@PathVariable("id") long id,
                                            @RequestParam("image") MultipartFile image) throws IOException {
        if (image.isEmpty()) {
            throw new IllegalArgumentException("Файл изображения не должен быть пустым");
        }
        String mime = image.getContentType();
        if (mime == null || !IMAGE_TYPES.contains(mime)) {
            mime = MediaType.APPLICATION_OCTET_STREAM_VALUE;
        }
        posts.updateImage(id, new PostImage(image.getBytes(), mime));
        return ResponseEntity.ok().build();
    }

    @GetMapping("/{id}/image")
    public ResponseEntity<byte[]> image(@PathVariable("id") long id) {
        PostImage image = posts.image(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(image.contentType()))
                .header("X-Content-Type-Options", "nosniff")
                .body(image.bytes());
    }

    public record PostRequest(Long id, String title, String text, List<String> tags) {
        public PostRequest {
            if (title == null || text == null || tags == null || tags.stream().anyMatch(Objects::isNull)) {
                throw new IllegalArgumentException("Заголовок, содержани и тэги обязательны для заполнения");
            }
        }
    }
}
