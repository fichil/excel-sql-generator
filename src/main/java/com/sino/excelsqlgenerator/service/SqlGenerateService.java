package com.sino.excelsqlgenerator.service;

import com.sino.excelsqlgenerator.model.PlaceRow;
import org.springframework.stereotype.Service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class SqlGenerateService {

    private static final String INSERT_COLUMNS =
            "(`rec_ver`,`creator`,`create_time`,`modifier`,`modify_time`,`EBPL_ID`,`ebpl_type`,`ebpl_code`,`ebpl_quick_code`," +
                    "`ebpl_name_cn`,`ebpl_name_en`,`ebpl_post_code`,`ebpl_is_able`,`ebpl_substr1`,`ebpl_substr2`,`ebpl_substr3`," +
                    "`ebpl_substr4`,`ebpl_substr5`,`ebpl_substr6`,`ebpl_substr7`,`ebpl_substr8`,`ebpl_subdate1`,`ebpl_subdate2`," +
                    "`ebpl_subdate3`,`ebpl_subdate4`,`ebpl_subdate5`,`ebpl_subnum1`,`ebpl_subnum2`,`ebpl_subnum3`,`ebpl_station_code`," +
                    "`ebpl_station_name`,`ebpl_parent_pm_code`,`ebpl_area_number`,`ebpl_path`)";

    public String generateSql(List<PlaceRow> rowList) {
        StringBuilder sqlBuilder = new StringBuilder();
        Set<String> uniqueKeySet = new LinkedHashSet<String>();

        int countryCount = 0;
        int provinceCount = 0;
        int cityCount = 0;
        int districtCount = 0;

        for (PlaceRow row : rowList) {
            if (appendCountrySql(sqlBuilder, uniqueKeySet, row)) {
                countryCount++;
            }
            if (appendProvinceSql(sqlBuilder, uniqueKeySet, row)) {
                provinceCount++;
            }
            if (appendCitySql(sqlBuilder, uniqueKeySet, row)) {
                cityCount++;
            }
            if (appendDistrictSql(sqlBuilder, uniqueKeySet, row)) {
                districtCount++;
            }
        }

        StringBuilder result = new StringBuilder();
        result.append("-- =====================================\n");
        result.append("-- SQL Generator Summary\n");
        result.append("-- COUNTRY : ").append(countryCount).append("\n");
        result.append("-- PROVINCE: ").append(provinceCount).append("\n");
        result.append("-- CITY    : ").append(cityCount).append("\n");
        result.append("-- DISTRICT: ").append(districtCount).append("\n");
        result.append("-- =====================================\n\n");
        result.append(sqlBuilder);

        return result.toString();
    }

    private boolean appendCountrySql(StringBuilder sqlBuilder, Set<String> set, PlaceRow row) {
        String code = safe(row.getCountryCode());
        String name = safe(row.getCountryName());

        if (isBlank(code) || isBlank(name)) {
            return false;
        }

        String key = "C|" + code;
        if (set.contains(key)) {
            return false;
        }
        set.add(key);

        buildInsertSql(
                sqlBuilder,
                "PLACE_COUNTRY",
                code,
                name,
                "",
                buildPath(code)
        );
        return true;
    }

    private boolean appendProvinceSql(StringBuilder sqlBuilder, Set<String> set, PlaceRow row) {
        String code = safe(row.getProvinceCode());
        String name = safe(row.getProvinceName());
        String parent = safe(row.getCountryCode());

        if (isBlank(code) || isBlank(name) || isBlank(parent)) {
            return false;
        }

        String key = "P|" + code + "|" + parent;
        if (set.contains(key)) {
            return false;
        }
        set.add(key);

        buildInsertSql(
                sqlBuilder,
                "PLACE_PROVINCE",
                code,
                name,
                parent,
                buildPath(parent, code)
        );
        return true;
    }

    private boolean appendCitySql(StringBuilder sqlBuilder, Set<String> set, PlaceRow row) {
        String code = safe(row.getCityCode());
        String name = safe(row.getCityName());
        String parent = safe(row.getProvinceCode());
        String countryCode = safe(row.getCountryCode());

        if (isBlank(code) || isBlank(name) || isBlank(parent) || isBlank(countryCode)) {
            return false;
        }

        String key = "CI|" + code + "|" + parent;
        if (set.contains(key)) {
            return false;
        }
        set.add(key);

        buildInsertSql(
                sqlBuilder,
                "PLACE_CITY",
                code,
                name,
                parent,
                buildPath(countryCode, parent, code)
        );
        return true;
    }

    private boolean appendDistrictSql(StringBuilder sqlBuilder, Set<String> set, PlaceRow row) {
        String code = safe(row.getDistrictCode());
        String name = safe(row.getDistrictName());
        String parent = safe(row.getCityCode());
        String countryCode = safe(row.getCountryCode());
        String provinceCode = safe(row.getProvinceCode());

        if (isBlank(code) || isBlank(name) || isBlank(parent) || isBlank(countryCode) || isBlank(provinceCode)) {
            return false;
        }

        String key = "D|" + code + "|" + parent;
        if (set.contains(key)) {
            return false;
        }
        set.add(key);

        buildInsertSql(
                sqlBuilder,
                "PLACE_DISTRICT",
                code,
                name,
                parent,
                buildPath(countryCode, provinceCode, parent, code)
        );
        return true;
    }

    private void buildInsertSql(StringBuilder sqlBuilder,
                                String type,
                                String code,
                                String name,
                                String parent,
                                String path) {

        String escType = esc(type);
        String escCode = esc(code);
        String escName = esc(name);
        String escParent = esc(parent);
        String escPath = esc(path);

        sqlBuilder.append("INSERT INTO `eb_place` ")
                .append(INSERT_COLUMNS)
                .append("\nSELECT ")
                .append("0, '150', NOW(), '150', NOW(), ")
                .append("NULL, '").append(escType).append("', '").append(escCode).append("', '").append(escCode).append("', ")
                .append("'").append(escName).append("', '").append(escName).append("', NULL, 'ENABLE', ")
                .append("NULL, NULL, NULL, NULL, NULL, NULL, NULL, NULL, ")
                .append("NULL, NULL, NULL, NULL, NULL, ")
                .append("NULL, NULL, NULL, ")
                .append("NULL, NULL, ");

        if (isBlank(parent)) {
            sqlBuilder.append("NULL, ");
        } else {
            sqlBuilder.append("'").append(escParent).append("', ");
        }

        sqlBuilder.append("NULL, ")
                .append("'").append(escPath).append("' ")
                .append("\nWHERE NOT EXISTS (")
                .append("SELECT 1 FROM `eb_place` WHERE `ebpl_type` = '").append(escType).append("' ")
                .append("AND `ebpl_code` = '").append(escCode).append("' ");

        if (isBlank(parent)) {
            sqlBuilder.append("AND (`ebpl_parent_pm_code` IS NULL OR `ebpl_parent_pm_code` = '')");
        } else {
            sqlBuilder.append("AND `ebpl_parent_pm_code` = '").append(escParent).append("'");
        }

        sqlBuilder.append(");\n\n");
    }

    private String buildPath(String... values) {
        StringBuilder sb = new StringBuilder();
        for (String value : values) {
            if (!isBlank(value)) {
                sb.append(value.trim()).append("#");
            }
        }
        return sb.toString();
    }

    private String esc(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("'", "''").trim();
    }

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}