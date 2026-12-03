package sk.upjs.dbs.kju;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class ApiPasswordConfiguration implements WebMvcConfigurer {

    private final ApiPasswordInterceptor apiPasswordInterceptor;

    public ApiPasswordConfiguration(ApiPasswordInterceptor apiPasswordInterceptor) {
        this.apiPasswordInterceptor = apiPasswordInterceptor;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(apiPasswordInterceptor);
    }
}