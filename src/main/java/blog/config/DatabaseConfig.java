package blog.config;

import blog.repository.CommentRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.jdbc.repository.config.AbstractJdbcConfiguration;
import org.springframework.data.jdbc.repository.config.EnableJdbcRepositories;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.DataSourceInitializer;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import javax.sql.DataSource;

@Configuration
@EnableTransactionManagement
@EnableJdbcRepositories(basePackageClasses = CommentRepository.class)
public class DatabaseConfig extends AbstractJdbcConfiguration {
    @Bean
    DataSource dataSource(Environment environment) {
        var dataSource = new DriverManagerDataSource(
                environment.getProperty("BLOG_DB_URL", "jdbc:postgresql://localhost:5432/blog"),
                environment.getProperty("BLOG_DB_USER", "blog"),
                environment.getRequiredProperty("BLOG_DB_PASSWORD"));
        dataSource.setDriverClassName(environment.getProperty("BLOG_DB_DRIVER", "org.postgresql.Driver"));
        return dataSource;
    }

    @Bean
    DataSourceInitializer schemaInitializer(DataSource dataSource) {
        var initializer = new DataSourceInitializer();
        initializer.setDataSource(dataSource);
        initializer.setDatabasePopulator(new ResourceDatabasePopulator(new ClassPathResource("schema.sql")));
        return initializer;
    }

    @Bean
    NamedParameterJdbcTemplate namedParameterJdbcOperations(DataSource dataSource) {
        return new NamedParameterJdbcTemplate(dataSource);
    }

    @Bean
    JdbcClient jdbcClient(NamedParameterJdbcTemplate operations) {
        return JdbcClient.create(operations);
    }

    @Bean
    DataSourceTransactionManager transactionManager(DataSource dataSource) {
        return new DataSourceTransactionManager(dataSource);
    }
}
