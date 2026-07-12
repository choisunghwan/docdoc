package kr.ddokddok.deliverable;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import kr.dogfoot.hwplib.object.HWPFile;
import kr.dogfoot.hwplib.reader.HWPReader;
import kr.dogfoot.hwplib.tool.textextractor.TextExtractMethod;
import kr.dogfoot.hwplib.tool.textextractor.TextExtractor;
import kr.dogfoot.hwpxlib.object.HWPXFile;
import kr.dogfoot.hwpxlib.reader.HWPXReader;
import kr.dogfoot.hwpxlib.tool.textextractor.TextMarks;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xslf.extractor.XSLFExtractor;
import org.apache.poi.xslf.usermodel.XMLSlideShow;
import org.apache.poi.xssf.extractor.XSSFExcelExtractor;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.stereotype.Component;

/**
 * 산출물 파일에서 순수 텍스트를 추출한다.
 * docx/xlsx/pptx는 Apache POI, hwp/hwpx(한컴오피스 전용 포맷)는 hwplib/hwpxlib, pdf는 Apache PDFBox를 쓴다.
 * pdf는 텍스트 레이어가 없는 스캔본/이미지 위주 문서면 추출 결과가 비어 있을 수 있다(OCR은 하지 않는다).
 */
@Component
public class DocumentTextExtractor {

    public String extract(Deliverable.FileType fileType, Path filePath) throws Exception {
        return switch (fileType) {
            case DOCX -> extractWord(filePath);
            case XLSX -> extractExcel(filePath);
            case PPTX -> extractPowerPoint(filePath);
            case HWP -> extractHwp(filePath);
            case HWPX -> extractHwpx(filePath);
            case PDF -> extractPdf(filePath);
        };
    }

    private String extractWord(Path filePath) throws IOException {
        try (InputStream in = Files.newInputStream(filePath);
             XWPFDocument document = new XWPFDocument(in);
             XWPFWordExtractor extractor = new XWPFWordExtractor(document)) {
            return extractor.getText();
        }
    }

    private String extractExcel(Path filePath) throws IOException {
        try (InputStream in = Files.newInputStream(filePath);
             XSSFWorkbook workbook = new XSSFWorkbook(in);
             XSSFExcelExtractor extractor = new XSSFExcelExtractor(workbook)) {
            extractor.setIncludeSheetNames(true);
            return extractor.getText();
        }
    }

    private String extractPowerPoint(Path filePath) throws IOException {
        try (InputStream in = Files.newInputStream(filePath);
             XMLSlideShow slideShow = new XMLSlideShow(in);
             XSLFExtractor extractor = new XSLFExtractor(slideShow)) {
            return extractor.getText();
        }
    }

    private String extractPdf(Path filePath) throws IOException {
        try (PDDocument document = Loader.loadPDF(filePath.toFile())) {
            return new PDFTextStripper().getText(document);
        }
    }

    private String extractHwp(Path filePath) throws Exception {
        HWPFile hwpFile = HWPReader.fromFile(filePath.toFile());
        return TextExtractor.extract(hwpFile, TextExtractMethod.InsertControlTextBetweenParagraphText);
    }

    private String extractHwpx(Path filePath) throws Exception {
        HWPXFile hwpxFile = HWPXReader.fromFile(filePath.toFile());
        TextMarks marks = new TextMarks();
        marks.paraSeparator("\n");
        marks.lineBreak("\n");
        marks.tableCellSeparator("\t");
        marks.tableRowSeparator("\n");
        return kr.dogfoot.hwpxlib.tool.textextractor.TextExtractor.extract(
                hwpxFile,
                kr.dogfoot.hwpxlib.tool.textextractor.TextExtractMethod.InsertControlTextBetweenParagraphText,
                true,
                marks);
    }
}
