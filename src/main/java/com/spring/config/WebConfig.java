package com.spring.config;

import java.io.File;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
     
        String reportPath = System.getProperty("user.home") + File.separator + "Pictures" + File.separator + "doctor-images" + File.separator;
        
        System.out.println("Image Storage Path: " + reportPath);
        registry.addResourceHandler("/doctor-photos/**")
                .addResourceLocations("file:/" + reportPath);
    }
}