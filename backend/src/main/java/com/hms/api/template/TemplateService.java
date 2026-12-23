package com.hms.api.template;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/** What each type of business starts with. The data is in V1__llogaria_dhe_shabllonet.sql. */
@Service
public class TemplateService {

    public record Module(String code, String name, String description, boolean open) {
    }

    /** modules maps a module code to true when it turns on by itself, false when only suggested. */
    public record BusinessType(String code, String name, boolean open, String itemKind,
                               List<String> steps, Map<String, Boolean> modules) {
    }

    private record TypeModule(String type, String module, boolean on) {
    }

    private final JdbcClient jdbc;

    TemplateService(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<Module> modules() {
        return jdbc.sql("SELECT kodi, emri, pershkrimi, i_hapur FROM moduli ORDER BY renditja")
                .query((rs, i) -> new Module(rs.getString(1), rs.getString(2), rs.getString(3), rs.getBoolean(4)))
                .list();
    }

    public List<BusinessType> types() {
        Map<String, Map<String, Boolean>> modules = jdbc.sql("SELECT lloji, moduli, ndizet FROM lloji_moduli")
                .query((rs, i) -> new TypeModule(rs.getString(1), rs.getString(2), rs.getBoolean(3)))
                .list().stream()
                .collect(Collectors.groupingBy(TypeModule::type,
                        Collectors.toMap(TypeModule::module, TypeModule::on)));
        return jdbc.sql("SELECT kodi, emri, i_hapur, lloji_artikullit, hapat FROM lloji_biznesit ORDER BY renditja")
                .query((rs, i) -> new BusinessType(rs.getString(1), rs.getString(2), rs.getBoolean(3), rs.getString(4),
                        List.of((String[]) rs.getArray(5).getArray()),
                        modules.getOrDefault(rs.getString(1), Map.of())))
                .list();
    }

    public BusinessType type(String code) {
        return types().stream().filter(type -> type.code().equals(code)).findFirst().orElse(null);
    }
}
