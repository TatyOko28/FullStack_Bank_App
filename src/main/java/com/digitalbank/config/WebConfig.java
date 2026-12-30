package com.digitalbank.config;

import java.util.List;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        // Routes gérées par Angular : un lien direct ou un rechargement renvoie toujours la page unique.
        for (String route : List.of("/connexion", "/inscription", "/app/**", "/admin/**")) {
            registry.addViewController(route).setViewName("forward:/index.html");
        }
    }
}
