package com.example.boss;

import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.YamlMapFactoryBean;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contract tests that keep backend controller routes aligned with the OpenAPI document used by the frontend.
 */
class OpenApiContractTests {

    private static final List<String> OPENAPI_HTTP_METHODS = List.of("get", "post", "put", "delete");

    private static final Comparator<Endpoint> ENDPOINT_COMPARATOR = Comparator
            .comparing(Endpoint::path)
            .thenComparing(Endpoint::method);

    /**
     * Verifies that every documented API endpoint exists in controllers and every controller endpoint is documented.
     *
     * @throws Exception when OpenAPI parsing or controller scanning fails
     */
    @Test
    void openApiPathsMatchControllerMappings() throws Exception {
        Set<Endpoint> documentedEndpoints = documentedEndpoints(loadOpenApiDocument());
        Set<Endpoint> controllerEndpoints = controllerEndpoints();

        assertThat(documentedEndpoints)
                .containsExactlyElementsOf(controllerEndpoints);
    }

    /**
     * Verifies that every OpenAPI operation exposes a JSON response schema for generated frontend clients.
     *
     * @throws Exception when OpenAPI parsing fails
     */
    @Test
    void openApiOperationsExposeJsonResponseSchema() throws Exception {
        Map<String, Object> document = loadOpenApiDocument();
        Map<String, Object> paths = map(document.get("paths"));
        Set<Endpoint> endpoints = documentedEndpoints(document);

        for (Endpoint endpoint : endpoints) {
            Map<String, Object> pathItem = map(paths.get(endpoint.path()));
            Map<String, Object> operation = map(pathItem.get(endpoint.method().toLowerCase(Locale.ROOT)));
            Map<String, Object> responses = map(operation.get("responses"));
            Map<String, Object> okResponse = map(responses.get("200"));
            Map<String, Object> content = map(okResponse.get("content"));
            Map<String, Object> json = map(content.get("application/json"));

            assertThat(json)
                    .as(endpoint + " must define an application/json schema")
                    .containsKey("schema");
        }
    }

    /**
     * Loads the repository OpenAPI document as a structured YAML map.
     *
     * @return parsed OpenAPI document
     * @throws Exception when YAML loading fails
     */
    private Map<String, Object> loadOpenApiDocument() throws Exception {
        YamlMapFactoryBean factory = new YamlMapFactoryBean();
        factory.setResources(new FileSystemResource(Path.of("docs", "openapi.yaml")));
        factory.afterPropertiesSet();
        Map<String, Object> document = factory.getObject();
        assertThat(document).isNotNull();
        return document;
    }

    /**
     * Extracts documented endpoints from the OpenAPI paths object.
     *
     * @param document parsed OpenAPI document
     * @return documented endpoint set
     */
    private Set<Endpoint> documentedEndpoints(Map<String, Object> document) {
        Map<String, Object> paths = map(document.get("paths"));
        Set<Endpoint> endpoints = endpointSet();
        for (Map.Entry<String, Object> pathEntry : paths.entrySet()) {
            Map<String, Object> pathItem = map(pathEntry.getValue());
            for (String httpMethod : OPENAPI_HTTP_METHODS) {
                if (pathItem.containsKey(httpMethod)) {
                    endpoints.add(new Endpoint(httpMethod.toUpperCase(Locale.ROOT), pathEntry.getKey()));
                }
            }
        }
        return endpoints;
    }

    /**
     * Extracts actual controller endpoints from Spring mapping annotations.
     *
     * @return controller endpoint set
     * @throws ClassNotFoundException when a scanned controller class cannot be loaded
     */
    private Set<Endpoint> controllerEndpoints() throws ClassNotFoundException {
        ClassPathScanningCandidateComponentProvider scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(RestController.class));

        Set<Endpoint> endpoints = endpointSet();
        for (BeanDefinition beanDefinition : scanner.findCandidateComponents("com.example.boss.controller")) {
            Class<?> controllerClass = Class.forName(beanDefinition.getBeanClassName());
            List<String> basePaths = requestMappingPaths(controllerClass.getAnnotation(RequestMapping.class));
            for (Method method : controllerClass.getDeclaredMethods()) {
                collectMethodEndpoints(endpoints, basePaths, method);
            }
        }
        return endpoints;
    }

    /**
     * Adds endpoints declared by one controller method.
     *
     * @param endpoints endpoint set to update
     * @param basePaths class-level base paths
     * @param method controller method
     */
    private void collectMethodEndpoints(Set<Endpoint> endpoints, List<String> basePaths, Method method) {
        GetMapping getMapping = method.getAnnotation(GetMapping.class);
        if (getMapping != null) {
            addEndpoints(endpoints, basePaths, "GET", mappingPaths(getMapping.value(), getMapping.path()));
        }

        PostMapping postMapping = method.getAnnotation(PostMapping.class);
        if (postMapping != null) {
            addEndpoints(endpoints, basePaths, "POST", mappingPaths(postMapping.value(), postMapping.path()));
        }

        PutMapping putMapping = method.getAnnotation(PutMapping.class);
        if (putMapping != null) {
            addEndpoints(endpoints, basePaths, "PUT", mappingPaths(putMapping.value(), putMapping.path()));
        }

        DeleteMapping deleteMapping = method.getAnnotation(DeleteMapping.class);
        if (deleteMapping != null) {
            addEndpoints(endpoints, basePaths, "DELETE", mappingPaths(deleteMapping.value(), deleteMapping.path()));
        }

        RequestMapping requestMapping = method.getAnnotation(RequestMapping.class);
        if (requestMapping != null && requestMapping.method().length > 0) {
            for (RequestMethod requestMethod : requestMapping.method()) {
                addEndpoints(endpoints, basePaths, requestMethod.name(),
                        mappingPaths(requestMapping.value(), requestMapping.path()));
            }
        }
    }

    /**
     * Adds endpoint combinations for class-level and method-level paths.
     *
     * @param endpoints endpoint set to update
     * @param basePaths class-level paths
     * @param httpMethod HTTP method
     * @param methodPaths method-level paths
     */
    private void addEndpoints(Set<Endpoint> endpoints,
                              List<String> basePaths,
                              String httpMethod,
                              List<String> methodPaths) {
        for (String basePath : basePaths) {
            for (String methodPath : methodPaths) {
                endpoints.add(new Endpoint(httpMethod, combinePaths(basePath, methodPath)));
            }
        }
    }

    /**
     * Extracts class-level request mapping paths.
     *
     * @param requestMapping request mapping annotation
     * @return mapping paths
     */
    private List<String> requestMappingPaths(RequestMapping requestMapping) {
        if (requestMapping == null) {
            return List.of("");
        }
        return mappingPaths(requestMapping.value(), requestMapping.path());
    }

    /**
     * Chooses non-empty mapping path aliases, falling back to the root path.
     *
     * @param values annotation value alias
     * @param paths annotation path alias
     * @return mapping paths
     */
    private List<String> mappingPaths(String[] values, String[] paths) {
        String[] selectedPaths = values.length > 0 ? values : paths;
        if (selectedPaths.length == 0) {
            return List.of("");
        }
        return Arrays.asList(selectedPaths);
    }

    /**
     * Combines class-level and method-level paths into one normalized OpenAPI-style path.
     *
     * @param basePath class-level path
     * @param methodPath method-level path
     * @return normalized path
     */
    private String combinePaths(String basePath, String methodPath) {
        String combined = "/" + trimSlashes(basePath) + "/" + trimSlashes(methodPath);
        String normalized = combined.replaceAll("/+", "/");
        return normalized.length() > 1 && normalized.endsWith("/")
                ? normalized.substring(0, normalized.length() - 1)
                : normalized;
    }

    /**
     * Removes leading and trailing slashes from a path segment.
     *
     * @param path raw path
     * @return path without edge slashes
     */
    private String trimSlashes(String path) {
        if (path == null || path.isBlank()) {
            return "";
        }
        return path.strip().replaceAll("^/+", "").replaceAll("/+$", "");
    }

    /**
     * Casts a parsed YAML value to a map.
     *
     * @param value parsed YAML value
     * @return typed map
     */
    @SuppressWarnings("unchecked")
    private Map<String, Object> map(Object value) {
        assertThat(value).isInstanceOf(Map.class);
        return (Map<String, Object>) value;
    }

    /**
     * Creates a deterministically ordered endpoint set for useful assertion output.
     *
     * @return endpoint set
     */
    private Set<Endpoint> endpointSet() {
        return new TreeSet<>(ENDPOINT_COMPARATOR);
    }

    /**
     * One HTTP method and path pair in the backend API surface.
     *
     * @param method HTTP method
     * @param path OpenAPI path
     */
    private record Endpoint(String method, String path) {
    }
}
