package blog;

import blog.config.WebConfig;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.transaction.annotation.Transactional;

@SpringJUnitWebConfig(WebConfig.class)
@TestPropertySource(properties = {
        "BLOG_DB_URL=jdbc:h2:mem:blog;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
        "BLOG_DB_DRIVER=org.h2.Driver",
        "BLOG_DB_USER=sa",
        "BLOG_DB_PASSWORD="
})
@Transactional
public class BaseBlogTest {
}
