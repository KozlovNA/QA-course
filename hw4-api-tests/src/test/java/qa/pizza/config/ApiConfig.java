package qa.pizza.config;

public final class ApiConfig {
    private ApiConfig() {
    }

    public static String baseUrl() {
        return System.getProperty("baseUrl", "http://localhost:8080");
    }
}
