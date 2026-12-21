package com.wint.resume.application;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** @param appUrl public base URL of the web app, which also serves /u/ and /api/ (absolute links and images) */
@ConfigurationProperties(prefix = "wint.resume")
public record ResumeProperties(@DefaultValue("http://localhost:5173") String appUrl) {
}
