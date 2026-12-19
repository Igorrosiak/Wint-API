package com.wint.shared.security;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Injects the authenticated user's id (the access token subject) into a controller parameter.
 * With {@code required = false} anonymous requests get {@code null}, for public endpoints whose
 * response is personalized when a user is signed in (e.g. whether they liked a post).
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface CurrentUserId {

  boolean required() default true;
}
