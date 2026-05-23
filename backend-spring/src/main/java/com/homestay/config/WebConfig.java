package com.homestay.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private static final Logger log = LoggerFactory.getLogger(WebConfig.class);

    @Value("${homestay.frontend-dist:}")
    private String frontendDistConfigured;

    /**
     * Supports two layouts: from {@code backend-spring} cwd use ../frontend/dist;
     * from repo root use frontend/dist.
     */
    public static Path resolveFrontendDist(String configured) {
        String userDir = System.getProperty("user.dir", ".");
        List<Path> candidates = new ArrayList<>();
        if (configured != null && !configured.isBlank()) {
            candidates.add(Path.of(configured).toAbsolutePath().normalize());
        }
        candidates.add(Path.of(userDir, "frontend", "dist").toAbsolutePath().normalize());
        candidates.add(Path.of(userDir, "..", "frontend", "dist").toAbsolutePath().normalize());
        for (Path p : candidates) {
            if (Files.isDirectory(p) && Files.exists(p.resolve("index.html"))) {
                return p;
            }
        }
        return candidates.isEmpty() ? Path.of(userDir) : candidates.get(0);
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOriginPatterns("*")
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH")
                .allowedHeaders("*");
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        Path dist = resolveFrontendDist(frontendDistConfigured);
        if (!Files.isDirectory(dist) || !Files.exists(dist.resolve("index.html"))) {
            log.warn(
                    "Frontend build dir (index.html) not found. Tried: {}."
                            + " Run npm run build in frontend, or set HOMESTAY_FRONTEND_DIST.",
                    dist.toAbsolutePath()
            );
            return;
        }
        log.info("Static frontend dir: {}", dist.toAbsolutePath());
        String location = dist.toUri().toString();
        if (!location.endsWith("/")) {
            location = location + "/";
        }
        registry.addResourceHandler("/", "/**")
                .addResourceLocations(location)
                .resourceChain(true)
                .addResolver(new PathResourceResolver() {
                    @Override
                    protected Resource getResource(String resourcePath, Resource location) throws IOException {
                        Resource r = super.getResource(resourcePath, location);
                        if (r != null && r.exists() && r.isReadable()) {
                            return r;
                        }
                        // Do not SPA-fallback /api/** to index.html (would return HTML and break JSON clients).
                        if (resourcePath != null
                                && (resourcePath.startsWith("api/") || "api".equals(resourcePath))) {
                            return null;
                        }
                        return super.getResource("index.html", location);
                    }
                });
    }
}
