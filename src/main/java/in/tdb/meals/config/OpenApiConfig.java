package in.tdb.meals.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI mealsOpenApi() {
        return new OpenAPI()
                .info(
                        new Info()
                                .title("TDB Meals Pre-Order Service")
                                .version("v1")
                                .description(
                                        "Vegetarian meal coupon pre-order API for temple board"
                                                + " dining halls."));
    }
}
