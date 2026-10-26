package com.centernit.webportal.common;

import org.springframework.core.MethodParameter;
import org.springframework.http.HttpHeaders;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;

/**
 * Позволяет объявлять в контроллерах параметр {@code Language lang}.
 * Порядок поиска языка: query-параметр {@code lang} → {@code language} → заголовок Accept-Language → RU.
 */
public class LanguageArgumentResolver implements HandlerMethodArgumentResolver {

    @Override
    public boolean supportsParameter(MethodParameter parameter) {
        return Language.class.equals(parameter.getParameterType());
    }

    @Override
    public Object resolveArgument(MethodParameter parameter,
                                  ModelAndViewContainer mavContainer,
                                  NativeWebRequest webRequest,
                                  WebDataBinderFactory binderFactory) {
        String value = webRequest.getParameter("lang");
        if (!StringUtils.hasText(value)) {
            value = webRequest.getParameter("language");
        }
        if (!StringUtils.hasText(value)) {
            value = webRequest.getHeader(HttpHeaders.ACCEPT_LANGUAGE);
        }
        return Language.from(value);
    }
}
