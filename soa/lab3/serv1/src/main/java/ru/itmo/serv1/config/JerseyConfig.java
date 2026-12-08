package ru.itmo.serv1.config;

import org.glassfish.jersey.jsonp.JsonProcessingFeature;
import org.glassfish.jersey.server.ResourceConfig;
import org.springframework.stereotype.Component;
import ru.itmo.serv1.resource.ApiExceptionMapper;
import ru.itmo.serv1.resource.PersonResource;

@Component
public class JerseyConfig extends ResourceConfig {
    public JerseyConfig() {
        register(PersonResource.class);
        register(ApiExceptionMapper.class);
        register(JsonProcessingFeature.class);
        property("jersey.config.server.response.setStatusOverSendError", true);
    }
}
