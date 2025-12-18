package tech.coffers.veloxsync.server.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

import java.io.IOException;

/**
 * SPA redirect configuration for Vue Router.
 * 
 * <p>
 * Ensures that all non-API, non-static requests are redirected to index.html
 * to support client-side routing. This prevents 404 errors when users refresh
 * the browser on SPA routes like /pipelines or /monitor/1.
 * 
 * <p>
 * This is critical for production JAR deployments where Spring Boot's
 * resource handling is stricter.
 */
@Configuration
public class SpaRedirectConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/**")
                .addResourceLocations("classpath:/static/")
                .resourceChain(true)
                .addResolver(new PathResourceResolver() {
                    @Override
                    protected Resource getResource(String resourcePath, Resource location) throws IOException {
                        Resource requestedResource = location.createRelative(resourcePath);

                        // If resource exists and is readable, serve it
                        if (requestedResource.exists() && requestedResource.isReadable()) {
                            return requestedResource;
                        }

                        // For API calls, return null (let other handlers process)
                        if (resourcePath.startsWith("api/") ||
                                resourcePath.startsWith("actuator/") ||
                                resourcePath.startsWith("h2-console/")) {
                            return null;
                        }

                        // For SPA routes, return index.html
                        return new ClassPathResource("/static/index.html");
                    }
                });
    }
}
