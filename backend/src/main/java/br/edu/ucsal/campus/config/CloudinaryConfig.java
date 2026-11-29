package br.edu.ucsal.campus.config;

import com.cloudinary.Cloudinary;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

@Configuration
public class CloudinaryConfig {

    private static final String CLOUD_NAME = "ljob4dlm";
    private static final String API_KEY = "824852737878178";
    private static final String API_SECRET = "UzXYfLlxGi7n6w-gexujNCvM5cg";

    @Bean
    public Cloudinary cloudinary() {
        return new Cloudinary(Map.of(
                "cloud_name", CLOUD_NAME,
                "api_key", API_KEY,
                "api_secret", API_SECRET,
                "secure", true
        ));
    }
}