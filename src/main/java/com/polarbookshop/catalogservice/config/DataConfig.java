package com.polarbookshop.catalogservice.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jdbc.repository.config.EnableJdbcAuditing;

// Kept off the main class so that slices such as @WebMvcTest do not load it.
@Configuration
@EnableJdbcAuditing
public class DataConfig {}
