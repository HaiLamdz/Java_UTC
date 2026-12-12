package com.bookstore.config;

import com.bookstore.service.TikiBookPromotionService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "tiki.promote-existing", havingValue = "true")
public class TikiPromotionRunner implements CommandLineRunner {
    private final TikiBookPromotionService promotionService;
    public TikiPromotionRunner(TikiBookPromotionService promotionService) { this.promotionService = promotionService; }
    @Override
    public void run(String... args) {
        System.out.println("Promoted Tiki books into the regular bookstore catalog: " + promotionService.promoteAll());
    }
}
