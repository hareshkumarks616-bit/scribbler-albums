package org.hareshkumar.SpringRest.config;

import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.info.License;
import io.swagger.v3.oas.annotations.security.SecurityScheme;

@Configuration
@OpenAPIDefinition(
    info = @Info(
        title = "Album API",
        version = "1.0", // Cleaned up version string
        description = "Spring Boot Restful API Demo by Haresh",
        termsOfService = "https://scribbler-cms.onrender.com/",
        contact = @Contact(
            name = "Scribbler-Blogs",
            email = "mailtohareshkumar616@gmail.com", 
            url = "https://scribbler-cms.onrender.com/"
        ),
        license = @License(
            name = "Apache 2.0",
            url = "https://www.apache.org/licenses/LICENSE-2.0"
        )
    )
)
// Added Security Scheme so you can authenticate inside Swagger UI
@SecurityScheme(
    name = "bearerAuth", // Can change to 'basicAuth' if you aren't using JWTs
    type = SecuritySchemeType.HTTP,
    scheme = "bearer",
    bearerFormat = "JWT"
)
public class SwaggerConfig {
}