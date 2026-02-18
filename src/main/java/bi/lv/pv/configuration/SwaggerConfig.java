package bi.lv.pv.configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.servers.Server;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;

@Configuration
public class SwaggerConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("API")
                        .description("VIVI REST API")
                        .version("1.0"))
                .addServersItem(new Server().url(""));
    }

    @Bean
    public OpenApiCustomizer openApiCustomizer() {
        return openApi -> {
            var accountIdHeader = new Parameter()
                    .in("header")
                    .name("Account-ID")
                    .required(true)
                    .schema(new StringSchema());

            var tokenHeader = new Parameter()
                    .in("header")
                    .name("Token")
                    .required(true)
                    .schema(new StringSchema());

            openApi.getPaths().values().forEach(pathItem ->
                    pathItem.readOperations().forEach(operation -> {
                        operation.addParametersItem(accountIdHeader);
                        operation.addParametersItem(tokenHeader);
                    })
            );

            openApi.setServers(new ArrayList<>());
        };
    }

    @Bean
    public GroupedOpenApi api(OpenApiCustomizer openApiCustomizer) {
        return GroupedOpenApi.builder()
                .group("API")
                .pathsToMatch("/**")
                .addOpenApiCustomizer(openApiCustomizer)
                .build();
    }

}
