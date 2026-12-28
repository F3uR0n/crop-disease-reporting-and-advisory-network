package com.cdran.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.i18n.LocaleChangeInterceptor;
import org.springframework.web.servlet.i18n.SessionLocaleResolver;

import java.nio.file.Paths;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * Bangla / English switching and serving uploaded case photos.
 * Any URL with ?lang=bn or ?lang=en changes the language for the session.
 * Views use #{key} and Spring picks messages_bn.properties or messages.properties.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Value("${app.upload.dir:uploads}")
    private String uploadDir;

    @Bean
    public LocaleResolver localeResolver() {
        SessionLocaleResolver resolver = new SessionLocaleResolver();
        resolver.setDefaultLocale(Locale.ENGLISH);
        return resolver;
    }

    /**
     * Uploaded case photos are files in the upload folder (not in the database).
     * This makes "uploads/cases/abc.jpg" on disk available at the URL /uploads/cases/abc.jpg.
     * SecurityConfig only lets logged-in users reach it.
     * File names are random UUIDs and never change, so the browser may keep a photo for 30 days.
     * "private" stops shared proxies from caching photos that need a login.
     * The background video and photo are cached for 7 days, so the 1080p video is not downloaded on every page.
     */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String folder = Paths.get(uploadDir).toAbsolutePath().toUri().toString();
        registry.addResourceHandler("/uploads/**").addResourceLocations(folder)
                .setCacheControl(CacheControl.maxAge(30, TimeUnit.DAYS).cachePrivate());
        registry.addResourceHandler("/images/**").addResourceLocations("classpath:/static/images/")
                .setCacheControl(CacheControl.maxAge(7, TimeUnit.DAYS).cachePublic());
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        LocaleChangeInterceptor interceptor = new LocaleChangeInterceptor();
        interceptor.setParamName("lang");
        registry.addInterceptor(interceptor);
    }
}
