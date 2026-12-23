package com.hms.api.business;

import com.hms.api.account.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/businesses")
class BusinessController {

    record NewBusinessBody(
            @NotNull UUID id,
            @NotBlank(message = "Shkruaj emrin e biznesit.") @Size(max = 120, message = "Emri është shumë i gjatë.") String name,
            @NotNull(message = "Zgjidh vendin.") Country country,
            @NotBlank(message = "Shkruaj qytetin.") @Size(max = 80, message = "Qyteti është shumë i gjatë.") String city,
            @NotBlank(message = "Zgjidh llojin e biznesit.") String type,
            @NotNull Set<@NotNull String> modules) {
    }

    record DetailsBody(
            @NotBlank(message = "Shkruaj emrin e biznesit.") @Size(max = 120, message = "Emri është shumë i gjatë.") String name,
            @NotBlank(message = "Shkruaj qytetin.") @Size(max = 80, message = "Qyteti është shumë i gjatë.") String city,
            @Size(max = 20, message = "Numri është shumë i gjatë.") String taxNumber,
            @Size(max = 200, message = "Emri është shumë i gjatë.") String legalName,
            @Size(max = 300, message = "Adresa është shumë e gjatë.") String address,
            Boolean vatRegistered,
            @Size(max = 40, message = "Llogaria është shumë e gjatë.") String bankAccount) {
    }

    record ModulesBody(@NotNull Set<@NotNull String> modules) {
    }

    private final BusinessService businesses;

    BusinessController(BusinessService businesses) {
        this.businesses = businesses;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    void create(CurrentUser user, @Valid @RequestBody NewBusinessBody body) {
        businesses.create(user, new BusinessService.NewBusiness(
                body.id(), body.name(), body.country(), body.city(), body.type(), body.modules()));
    }

    @GetMapping("/{businessId}")
    BusinessService.Panel panel(CurrentUser user, @PathVariable UUID businessId) {
        return businesses.panel(user, businessId);
    }

    @GetMapping("/{businessId}/details")
    BusinessService.DetailsView details(CurrentUser user, @PathVariable UUID businessId) {
        return businesses.details(user, businessId);
    }

    @PutMapping("/{businessId}/details")
    BusinessService.DetailsView updateDetails(CurrentUser user, @PathVariable UUID businessId,
                                              @Valid @RequestBody DetailsBody body) {
        return businesses.updateDetails(user, businessId, new BusinessService.Details(
                body.name(), body.city(), body.taxNumber(), body.legalName(), body.address(),
                body.vatRegistered(), body.bankAccount()));
    }

    @PutMapping("/{businessId}/modules")
    List<String> setModules(CurrentUser user, @PathVariable UUID businessId, @Valid @RequestBody ModulesBody body) {
        return businesses.setModules(user, businessId, body.modules());
    }
}
