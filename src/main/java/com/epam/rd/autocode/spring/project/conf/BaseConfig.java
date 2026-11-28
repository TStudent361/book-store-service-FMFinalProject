package com.epam.rd.autocode.spring.project.conf;

import org.modelmapper.ModelMapper;
import org.modelmapper.convention.MatchingStrategies;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.i18n.CookieLocaleResolver;
import org.springframework.web.servlet.i18n.LocaleChangeInterceptor;

import java.util.Locale;

/**
 * Загальна конфігурація застосунку (BaseConfigTest перевіряє наявність @Configuration).
 *
 * Тут:
 *  1) ModelMapper - автоматичне копіювання полів між сутностями і DTO;
 *  2) Інтернаціоналізація (i18n): мова зберігається в cookie "lang",
 *     перемикається параметром ?lang=en або ?lang=uk.
 *
 * Cookie замість сесії обрано навмисно: пізніше ми зробимо автентифікацію
 * stateless (JWT), тож мова не повинна залежати від серверної сесії.
 */
@Configuration
public class BaseConfig implements WebMvcConfigurer {

    @Bean
    public ModelMapper modelMapper() {
        ModelMapper mapper = new ModelMapper();
        mapper.getConfiguration()
                // поля зіставляються лише за точним збігом імен
                .setMatchingStrategy(MatchingStrategies.STRICT)
                // null з DTO не перезаписує існуючі значення сутності
                .setSkipNullEnabled(true);
        return mapper;
    }

    /**
     * Визначає мову поточного користувача. Ім'я біна МАЄ бути "localeResolver",
     * інакше Spring його не підхопить.
     */
    @Bean
    public LocaleResolver localeResolver() {
        CookieLocaleResolver resolver = new CookieLocaleResolver("lang");
        resolver.setDefaultLocale(Locale.ENGLISH); // мова за замовчуванням - англійська
        return resolver;
    }

    /**
     * Перехоплювач: якщо в URL є ?lang=uk, змінює мову користувача.
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        LocaleChangeInterceptor interceptor = new LocaleChangeInterceptor();
        interceptor.setParamName("lang");
        registry.addInterceptor(interceptor);
    }
}
