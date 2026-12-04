package com.banque.soap;

import java.util.List;
import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.ws.config.annotation.EnableWs;
import org.springframework.ws.config.annotation.WsConfigurer;
import org.springframework.ws.server.EndpointInterceptor;
import org.springframework.ws.soap.server.endpoint.interceptor.PayloadValidatingInterceptor;
import org.springframework.ws.transport.http.MessageDispatcherServlet;
import org.springframework.ws.wsdl.wsdl11.DefaultWsdl11Definition;
import org.springframework.xml.xsd.SimpleXsdSchema;
import org.springframework.xml.xsd.XsdSchema;

@EnableWs
@Configuration
public class WebServiceConfig implements WsConfigurer {

    /** Expose le service SOAP sous /ws. */
    @Bean
    public ServletRegistrationBean<MessageDispatcherServlet> soapServlet(ApplicationContext context) {
        var servlet = new MessageDispatcherServlet();
        servlet.setApplicationContext(context);
        servlet.setTransformWsdlLocations(true);
        var registration = new ServletRegistrationBean<>(servlet, "/ws/*");
        registration.setName("soapServlet");
        return registration;
    }


    @Override
    public void addInterceptors(List<EndpointInterceptor> interceptors) {
        var validation = new PayloadValidatingInterceptor();
        validation.setXsdSchema(banqueSchema());
        validation.setValidateRequest(true);
        interceptors.add(validation);
    }

    @Bean
    public XsdSchema banqueSchema() {
        return new SimpleXsdSchema(new ClassPathResource("xsd/banque.xsd"));
    }

    // WSDL publié sur /ws/banque.wsdl
    @Bean(name = "banque")
    public DefaultWsdl11Definition wsdl(XsdSchema banqueSchema) {
        var def = new DefaultWsdl11Definition();
        def.setPortTypeName("BanquePort");
        def.setLocationUri("/ws");
        def.setTargetNamespace("http://banque.com/soap");
        def.setSchema(banqueSchema);
        return def;
    }
}