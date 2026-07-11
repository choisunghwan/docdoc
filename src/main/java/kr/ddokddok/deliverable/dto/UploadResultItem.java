package kr.ddokddok.deliverable.dto;

public record UploadResultItem(
        String filename,
        boolean success,
        DeliverableSummaryResponse deliverable,
        String errorMessage
) {
    public static UploadResultItem success(String filename, DeliverableSummaryResponse deliverable) {
        return new UploadResultItem(filename, true, deliverable, null);
    }

    public static UploadResultItem failure(String filename, String errorMessage) {
        return new UploadResultItem(filename, false, null, errorMessage);
    }
}
