package com.bookstore.config;

import com.bookstore.service.ImportedBookCleanupService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "catalog.cleanup-imported", havingValue = "true")
public class ImportedBookCleanupRunner implements CommandLineRunner {
    private final ImportedBookCleanupService cleanup;
    public ImportedBookCleanupRunner(ImportedBookCleanupService cleanup) { this.cleanup = cleanup; }
    @Override public void run(String... args) { System.out.println("Cleaned imported book details: " + cleanup.clean()); }
}
