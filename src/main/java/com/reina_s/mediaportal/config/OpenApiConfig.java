package com.reina_s.mediaportal.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI mediaPortalOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Media Portal CMS API")
                        .description("""
                                REST API системы управления контентом медиапортала.
                                Статьи, видео, подкасты и эпизоды хранятся в PostgreSQL,
                                комментарии с вложенными ответами — в MongoDB.
                                """)
                        .version("1.0.0"))
                .addServersItem(new Server()
                        .url("http://localhost:8080")
                        .description("Локальный запуск через Docker Compose"));
    }
}
