package kr.ddokddok.deliverable;

import java.io.IOException;
import java.io.InputStream;
import org.apache.poi.xslf.extractor.XSLFExtractor;
import org.apache.poi.xslf.usermodel.XMLSlideShow;
import org.apache.poi.xssf.extractor.XSSFExcelExtractor;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.stereotype.Component;

/**
 * Apache POI로 docx/xlsx/pptx에서 순수 텍스트를 추출한다.
 */
@Component
public class PoiTextExtractor {

    public String extract(Deliverable.FileType fileType, InputStream inputStream) throws IOException {
        return switch (fileType) {
            case DOCX -> extractWord(inputStream);
            case XLSX -> extractExcel(inputStream);
            case PPTX -> extractPowerPoint(inputStream);
        };
    }

    private String extractWord(InputStream inputStream) throws IOException {
        XWPFDocument document = new XWPFDocument(inputStream);
        try (XWPFWordExtractor extractor = new XWPFWordExtractor(document)) {
            return extractor.getText();
        }
    }

    private String extractExcel(InputStream inputStream) throws IOException {
        XSSFWorkbook workbook = new XSSFWorkbook(inputStream);
        try (XSSFExcelExtractor extractor = new XSSFExcelExtractor(workbook)) {
            extractor.setIncludeSheetNames(true);
            return extractor.getText();
        }
    }

    private String extractPowerPoint(InputStream inputStream) throws IOException {
        XMLSlideShow slideShow = new XMLSlideShow(inputStream);
        try (XSLFExtractor extractor = new XSLFExtractor(slideShow)) {
            return extractor.getText();
        }
    }
}
