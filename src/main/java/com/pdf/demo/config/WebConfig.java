package com.pdf.demo.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Web MVC configuration.
 *
 * <p>Registers a custom MappingJackson2HttpMessageConverter that also
 * accepts application/octet-stream. Some clients upload JSON payloads in
 * multipart parts without setting a Content-Type; treating octet-stream as
 * JSON allows the Jackson converter to attempt deserialization from the raw bytes.
 *
 * <p>Note: accepting application/octet-stream may have side-effects for other
 * endpoints that legitimately use octet-stream. Keep this narrow and consider
 * alternative approaches (explicit JSON parts, client fixes) if possible.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    /**
     * Configure message converters used by Spring MVC.
     *
     * <p>Adds a MappingJackson2HttpMessageConverter that advertises support for
     * application/octet-stream in addition to its default media types. This
     * makes Jackson-based @RequestPart deserialization tolerant of parts sent
     * without a JSON content type.
     *
     * @param converters the list of configured converters to modify
     */
    @Override
    public void configureMessageConverters(List<HttpMessageConverter<?>> converters) {

        // Add an instance that expands supported media types.
        converters.add(new MappingJackson2HttpMessageConverter() {
            @Override
            public List<MediaType> getSupportedMediaTypes() {
                List<MediaType> types = new ArrayList<>(super.getSupportedMediaTypes());
                // Also accept application/octet-stream so JSON can be parsed from raw binary parts.
                types.add(MediaType.APPLICATION_OCTET_STREAM);
                return Collections.unmodifiableList(types);
            }
        });
    }
}