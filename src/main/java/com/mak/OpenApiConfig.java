package com.mak;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI aiPdfOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("AI PDF Search API")
                        .description("Ask questions against the ingested system design PDF.")
                        .version("v1")
                        .contact(new Contact().name("AI PDF Project")));
    }
}
