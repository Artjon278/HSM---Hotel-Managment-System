package com.hms.api.business;

import com.hms.api.HmsProperties;
import com.hms.api.account.CurrentUser;
import com.hms.api.common.ApiException;
import com.hms.api.common.Text;
import com.hms.api.template.TemplateService;
import com.hms.api.template.TemplateService.BusinessType;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class BusinessService {

    public record BusinessSummary(UUID id, String name, String role) {
    }

    record NewBusiness(UUID id, String name, Country country, String city, String type, Set<String> modules) {
    }

    record Details(String name, String city, String taxNumber, String legalName, String address,
                   Boolean vatRegistered, String bankAccount) {
    }

    /** done is null when the part it belongs to is not built yet. */
    record Step(String code, Boolean done) {
    }

    record Panel(UUID id, String name, String country, String city, String currency, String type, String itemKind,
                 Instant trialEndsAt, String role, Set<Permission> permissions, List<String> modules,
                 List<Step> steps) {
    }

    record DetailsView(String name, String city, String taxNumberName, String taxNumber, boolean taxNumberVerified,
                       String legalName, String address, Boolean vatRegistered, String bankAccount) {
    }

    private final Tenant tenant;
    private final TemplateService templates;
    private final HmsProperties properties;
    private final ObjectMapper json;

    BusinessService(Tenant tenant, TemplateService templates, HmsProperties properties, ObjectMapper json) {
        this.tenant = tenant;
        this.templates = templates;
        this.properties = properties;
        this.json = json;
    }

    public List<BusinessSummary> listFor(CurrentUser user) {
        return tenant.asUser(user, jdbc -> jdbc.sql("""
                        SELECT b.id, b.emri, a.roli
                        FROM anetari a JOIN biznesi b ON b.id = a.biznesi_id
                        WHERE a.perdoruesi_id = :user AND a.aktiv
                        ORDER BY b.krijuar_me""")
                .param("user", user.id())
                .query((rs, i) -> new BusinessSummary(rs.getObject(1, UUID.class), rs.getString(2), rs.getString(3)))
                .list());
    }

    /** Creates the business with its first branch, owner and modules. Sending the same id twice creates one. */
    void create(CurrentUser user, NewBusiness request) {
        BusinessType type = templates.type(request.type());
        if (type == null || !type.open()) {
            throw ApiException.badRequest("invalid", "type", "Ky lloj biznesi nuk është hapur ende.");
        }
        requireOpenModules(request.modules());

        UUID ownerId = UUID.randomUUID();
        boolean created = tenant.create(request.id(), ownerId, scope -> {
            int added = scope.sql("""
                            INSERT INTO biznesi (id, emri, vendi, qyteti, lloji, monedha, prova_deri)
                            VALUES (:business, :name, :country, :city, :type, :currency,
                                    now() + make_interval(days => :trial))
                            ON CONFLICT DO NOTHING""")
                    .param("name", request.name().trim()).param("country", request.country().name())
                    .param("city", request.city().trim()).param("type", type.code())
                    .param("currency", request.country().currency()).param("trial", properties.trialDays())
                    .update();
            if (added == 0) {
                return false;
            }
            scope.sql("INSERT INTO dega (biznesi_id, emri, qyteti) VALUES (:business, 'Dega kryesore', :city)")
                    .param("city", request.city().trim()).update();
            scope.sql("""
                            INSERT INTO anetari (id, biznesi_id, perdoruesi_id, emri, roli)
                            VALUES (:id, :business, :user, :name, 'pronar')""")
                    .param("id", ownerId).param("user", user.id()).param("name", user.name()).update();
            writeModules(scope, request.modules());
            scope.log("biznesi.krijuar", request.id(), Map.of("lloji", type.code(), "modulet", request.modules()));
            // The admin backend turns this into a buyer with the same id.
            scope.sql("""
                            INSERT INTO dergesa (biznesi_id, lloji, permbajtja)
                            VALUES (:business, 'biznesi.krijuar', CAST(:body AS jsonb))""")
                    .param("body", json.writeValueAsString(Map.of(
                            "biznesi_id", request.id(), "emri", request.name().trim(),
                            "vendi", request.country().name(), "qyteti", request.city().trim(),
                            "lloji", type.code(), "pronari", user.name(), "email", user.email())))
                    .update();
            return true;
        });
        if (!created && listFor(user).stream().noneMatch(business -> business.id().equals(request.id()))) {
            throw ApiException.conflict("id_taken", null, "Biznesi nuk u krijua. Provo përsëri.");
        }
    }

    Panel panel(CurrentUser user, UUID businessId) {
        return tenant.in(businessId, user, scope -> {
            List<String> modules = modules(scope);
            List<Step> steps = steps(scope);
            return scope.sql("""
                            SELECT b.*, l.lloji_artikullit
                            FROM biznesi b JOIN lloji_biznesit l ON l.kodi = b.lloji
                            WHERE b.id = :business""")
                    .query((rs, i) -> new Panel(businessId, rs.getString("emri"), rs.getString("vendi"),
                            rs.getString("qyteti"), rs.getString("monedha"), rs.getString("lloji"),
                            rs.getString("lloji_artikullit"),
                            rs.getObject("prova_deri", OffsetDateTime.class).toInstant(),
                            scope.role().name().toLowerCase(Locale.ROOT), scope.role().permissions(),
                            modules, steps))
                    .single();
        });
    }

    DetailsView details(CurrentUser user, UUID businessId) {
        return tenant.in(businessId, user, Permission.SETTINGS, this::readDetails);
    }

    DetailsView updateDetails(CurrentUser user, UUID businessId, Details details) {
        return tenant.in(businessId, user, Permission.SETTINGS, scope -> {
            Country country = Country.valueOf(scope.sql("SELECT vendi FROM biznesi WHERE id = :business")
                    .query(String.class).single());
            String taxNumber = Text.orNull(details.taxNumber());
            if (taxNumber != null) {
                taxNumber = taxNumber.toUpperCase(Locale.ROOT);
                if (!country.acceptsTaxNumber(taxNumber)) {
                    throw ApiException.badRequest("invalid", "taxNumber", country.taxNumberHint());
                }
            }
            scope.sql("""
                            UPDATE biznesi SET emri = :name, qyteti = :city, numri_tatimor = :tax, emri_ligjor = :legal,
                                   adresa = :address, ne_tvsh = :vat, llogaria_bankare = :bank
                            WHERE id = :business""")
                    .param("name", details.name().trim()).param("city", details.city().trim())
                    .param("tax", taxNumber).param("legal", Text.orNull(details.legalName()))
                    .param("address", Text.orNull(details.address())).param("vat", details.vatRegistered())
                    .param("bank", Text.orNull(details.bankAccount()))
                    .update();
            scope.log("biznesi.ndryshuar", businessId, Map.of());
            return readDetails(scope);
        });
    }

    /** Turning a module off only hides it. Its data stays. */
    List<String> setModules(CurrentUser user, UUID businessId, Set<String> modules) {
        requireOpenModules(modules);
        return tenant.in(businessId, user, Permission.SETTINGS, scope -> {
            scope.sql("UPDATE biznesi_moduli SET ndezur = false WHERE biznesi_id = :business").update();
            writeModules(scope, modules);
            scope.log("modulet.ndryshuar", businessId, Map.of("modulet", modules));
            return modules(scope);
        });
    }

    private DetailsView readDetails(Tenant.Scope scope) {
        return scope.sql("SELECT * FROM biznesi WHERE id = :business")
                .query((rs, i) -> new DetailsView(rs.getString("emri"), rs.getString("qyteti"),
                        Country.valueOf(rs.getString("vendi")).taxNumberName(), rs.getString("numri_tatimor"),
                        rs.getObject("numri_tatimor_verifikuar_me") != null, rs.getString("emri_ligjor"),
                        rs.getString("adresa"), (Boolean) rs.getObject("ne_tvsh"), rs.getString("llogaria_bankare")))
                .single();
    }

    private void writeModules(Tenant.Scope scope, Set<String> modules) {
        for (String module : modules) {
            scope.sql("""
                            INSERT INTO biznesi_moduli (biznesi_id, moduli, ndezur) VALUES (:business, :module, true)
                            ON CONFLICT (biznesi_id, moduli) DO UPDATE SET ndezur = true""")
                    .param("module", module).update();
        }
    }

    private List<String> modules(Tenant.Scope scope) {
        return scope.sql("""
                        SELECT m.kodi FROM biznesi_moduli bm JOIN moduli m ON m.kodi = bm.moduli
                        WHERE bm.biznesi_id = :business AND bm.ndezur ORDER BY m.renditja""")
                .query(String.class).list();
    }

    private List<Step> steps(Tenant.Scope scope) {
        List<String> codes = scope.sql("""
                        SELECT hapi FROM biznesi b JOIN lloji_biznesit l ON l.kodi = b.lloji,
                             unnest(l.hapat) WITH ORDINALITY AS h (hapi, nr)
                        WHERE b.id = :business ORDER BY nr""")
                .query(String.class).list();
        List<Step> steps = new ArrayList<>();
        for (String code : codes) {
            String question = switch (code) {
                case "artikulli" -> "SELECT EXISTS (SELECT 1 FROM artikulli WHERE biznesi_id = :business)";
                case "klienti" -> "SELECT EXISTS (SELECT 1 FROM klienti WHERE biznesi_id = :business)";
                case "punonjesi" ->
                        "SELECT EXISTS (SELECT 1 FROM anetari WHERE biznesi_id = :business AND roli <> 'pronar')";
                default -> null;
            };
            steps.add(new Step(code, question == null ? null : scope.sql(question).query(Boolean.class).single()));
        }
        return steps;
    }

    private void requireOpenModules(Set<String> modules) {
        Set<String> open = templates.modules().stream().filter(TemplateService.Module::open)
                .map(TemplateService.Module::code).collect(Collectors.toSet());
        if (!open.containsAll(modules)) {
            throw ApiException.badRequest("invalid", "modules", "Një nga modulet nuk është hapur ende.");
        }
    }
}
