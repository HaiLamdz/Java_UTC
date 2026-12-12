package com.bookstore.config;

import com.bookstore.service.TikiImportService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "tiki.import", name = "category")
public class TikiImportRunner implements CommandLineRunner {
    private final TikiImportService importService;
    private final org.springframework.core.env.Environment environment;

    public TikiImportRunner(TikiImportService importService, org.springframework.core.env.Environment environment) {
        this.importService = importService;
        this.environment = environment;
    }

    @Override
    public void run(String... args) throws Exception {
        long category = Long.parseLong(environment.getProperty("tiki.import.category"));
        int pages = environment.getProperty("tiki.import.pages", Integer.class, 1);
        int count = importService.importCategory(category, pages);
        System.out.println("Tiki import completed: " + count + " book products stored.");
    }
}
