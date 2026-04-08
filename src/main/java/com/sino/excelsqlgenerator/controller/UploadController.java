package com.sino.excelsqlgenerator.controller;

import com.sino.excelsqlgenerator.model.PlaceRow;
import com.sino.excelsqlgenerator.service.SqlGenerateService;
import org.apache.poi.ss.usermodel.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Controller
public class UploadController {

    @Autowired
    private SqlGenerateService sqlGenerateService;

    @PostMapping("/upload")
    public String upload(MultipartFile file) {
        try {
            List<PlaceRow> rowList = parseExcel(file);
            String sql = sqlGenerateService.generateSql(rowList);

            System.out.println("======== Generated SQL Start ========");
//            System.out.println(sql);
            System.out.println("======== Generated SQL End ========");
        } catch (Exception e) {
            e.printStackTrace();
        }

        return "index";
    }

    @PostMapping("/downloadSql")
    public ResponseEntity<byte[]> downloadSql(MultipartFile file) {
        try {
            List<PlaceRow> rowList = parseExcel(file);
            String sql = sqlGenerateService.generateSql(rowList);

            String fileName = "eb_place_import.sql";

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + fileName)
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .body(sql.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.internalServerError()
                    .body(("Generate sql file failed: " + e.getMessage()).getBytes(StandardCharsets.UTF_8));
        }
    }

    private List<PlaceRow> parseExcel(MultipartFile file) throws Exception {
        List<PlaceRow> rowList = new ArrayList<PlaceRow>();

        InputStream inputStream = file.getInputStream();
        Workbook workbook = WorkbookFactory.create(inputStream);
        Sheet sheet = workbook.getSheetAt(0);

        for (int i = 1; i <= sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);
            if (row == null) {
                continue;
            }

            PlaceRow placeRow = new PlaceRow();
            placeRow.setCountryCode(clean(getCellValue(row.getCell(0))));
            placeRow.setCountryName(clean(getCellValue(row.getCell(1))));
            placeRow.setProvinceCode(clean(getCellValue(row.getCell(2))));
            placeRow.setProvinceName(clean(getCellValue(row.getCell(3))));
            placeRow.setCityCode(clean(getCellValue(row.getCell(4))));
            placeRow.setCityName(clean(getCellValue(row.getCell(5))));
            placeRow.setDistrictCode(clean(getCellValue(row.getCell(6))));
            placeRow.setDistrictName(clean(getCellValue(row.getCell(7))));

            if (isEmptyRow(placeRow)) {
                continue;
            }

            rowList.add(placeRow);
        }

        workbook.close();
        return rowList;
    }

    private boolean isEmptyRow(PlaceRow row) {
        return isBlank(row.getCountryCode())
                && isBlank(row.getCountryName())
                && isBlank(row.getProvinceCode())
                && isBlank(row.getProvinceName())
                && isBlank(row.getCityCode())
                && isBlank(row.getCityName())
                && isBlank(row.getDistrictCode())
                && isBlank(row.getDistrictName());
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private String getCellValue(Cell cell) {
        if (cell == null) {
            return "";
        }

        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue().trim();
            case NUMERIC:
                return String.valueOf((long) cell.getNumericCellValue());
            case BOOLEAN:
                return String.valueOf(cell.getBooleanCellValue());
            default:
                return "";
        }
    }

    private String clean(String value) {
        if (value == null) {
            return "";
        }
        return value.trim()
                .replace(",", "")
                .replace("，", "")
                .replace(";", "")
                .replace("；", "");
    }
}