package com.hms.api.template;

import com.hms.api.HmsProperties;
import com.hms.api.business.Country;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;

/** Everything the signup screens need before there is an account. */
@RestController
class TemplateController {

    record CountryOption(String code, String name, String currency) {
    }

    record SignupOptions(String productName, int trialDays, List<CountryOption> countries,
                         List<TemplateService.BusinessType> types, List<TemplateService.Module> modules) {
    }

    private final TemplateService templates;
    private final HmsProperties properties;

    TemplateController(TemplateService templates, HmsProperties properties) {
        this.templates = templates;
        this.properties = properties;
    }

    @GetMapping("/api/v1/signup-options")
    SignupOptions options() {
        return new SignupOptions(properties.productName(), properties.trialDays(),
                Arrays.stream(Country.values())
                        .map(country -> new CountryOption(country.name(), country.label(), country.currency())).toList(),
                templates.types(), templates.modules());
    }
}
