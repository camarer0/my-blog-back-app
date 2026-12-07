package blog;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.context.WebApplicationContext;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup;

class BlogMvcTest extends BaseBlogTest {
    @Autowired
    WebApplicationContext context;
    private MockMvc mvc;
    private final ObjectMapper json = new ObjectMapper();

    @BeforeEach
    void setUp() {
        mvc = webAppContextSetup(context).build();
    }

    @Test
    @DisplayName("Создаёт пост, показывает его в ленте, обновляет и удаляет")
    void publishesReadsUpdatesAndDeletesPost() throws Exception {
        long id = createPost();
        String path = "/api/posts/" + id;

        assertEquals("**Текст заметки**", response(mvc.perform(post(path))).get("text").asText());
        var feed = response(mvc.perform(get("/api/posts")
                .param("search", "#заметка").param("pageNumber", "1").param("pageSize", "5")));
        assertEquals(id, feed.get("posts").get(0).get("id").asLong());
        assertEquals(1, feed.get("lastPage").asInt());
        assertFalse(feed.get("hasNext").asBoolean());

        mvc.perform(post(path + "/likes")).andExpect(status().isOk()).andExpect(content().string("1"));
        var updated = response(mvc.perform(put(path).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"id":%d,"title":"Обновлённая заметка","text":"Новый текст","tags":[]}
                        """.formatted(id))));
        assertEquals("Обновлённая заметка", updated.get("title").asText());
        assertEquals(1, updated.get("likesCount").asInt());

        byte[] image = {1, 2, 3};
        mvc.perform(multipart(HttpMethod.PUT, path + "/image")
                        .file(new MockMultipartFile("image", "обложка.png", "image/png", image)))
                .andExpect(status().isOk());
        mvc.perform(get(path + "/image")).andExpect(status().isOk())
                .andExpect(content().contentType("image/png")).andExpect(content().bytes(image));

        mvc.perform(delete(path)).andExpect(status().isOk());
        mvc.perform(post(path)).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Управляет комментариями и проверяет их принадлежность посту")
    void exercisesCommentsAndChecksPostOwnership() throws Exception {
        long postId = createPost();
        long otherId = createPost();
        String path = "/api/posts/" + postId + "/comments";
        long id = response(mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"text":"Первый комментарий","postId":%d}
                        """.formatted(postId)))).get("id").asLong();

        assertEquals(1, response(mvc.perform(get(path))).size());
        assertEquals("Первый комментарий", response(mvc.perform(get(path + "/" + id))).get("text").asText());
        mvc.perform(get("/api/posts/" + otherId + "/comments/" + id)).andExpect(status().isNotFound());

        var updated = response(mvc.perform(put(path + "/" + id).contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"id":%d,"text":"Отредактированный комментарий","postId":%d}
                        """.formatted(id, postId))));
        assertEquals("Отредактированный комментарий", updated.get("text").asText());
        mvc.perform(delete(path + "/" + id)).andExpect(status().isOk());
        assertEquals(0, response(mvc.perform(get(path))).size());
    }

    @Test
    @DisplayName("Отклоняет запрос без строки поиска или с неверным размером страницы")
    void rejectsMissingSearchOrInvalidPageSize() throws Exception {
        mvc.perform(get("/api/posts").param("pageNumber", "1").param("pageSize", "5"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/posts").param("search", "").param("pageNumber", "1").param("pageSize", "0"))
                .andExpect(status().isBadRequest());
    }

    private long createPost() throws Exception {
        return response(mvc.perform(post("/api/posts").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"title":"Первая заметка","text":"**Текст заметки**","tags":["заметка"]}
                        """))).get("id").asLong();
    }

    private JsonNode response(ResultActions result) throws Exception {
        return json.readTree(result.andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray());
    }
}
