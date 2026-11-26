package config;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

/** Reads UTF-8 application properties without selecting or creating repositories. */
public final class ConfigLoader {
    private ConfigLoader() {}

    /**
     * Reads application configuration.
     * @param fileName configuration file path, relative to the working directory
     * @return the loaded properties
     * @throws IOException if the configuration cannot be read
     */
    public static Properties load(String fileName) throws IOException {
        Properties properties = new Properties();
        try (BufferedReader reader = new BufferedReader(new FileReader(fileName, StandardCharsets.UTF_8))) {
            properties.load(reader);
        }
        return properties;
    }

    /**
     * Reads page size for application configuration
     * @param properties app properties
     * @return page size for database paging
     * @throws IllegalArgumentException if the page number is not a positive integer
     */
    public static int readPageSize(Properties properties) {
        String value = properties.getProperty("page.size", "5").trim();

        int pageSize;
        try {
            pageSize = Integer.parseInt(value);
        }
        catch (NumberFormatException e) {
            throw new IllegalArgumentException("page.size must be a positive integer.", e);
        }

        if (pageSize <= 0) {
            throw new IllegalArgumentException("page.size must be a positive integer.");
        }

        return pageSize;
    }
}
