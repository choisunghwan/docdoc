package kr.ddokddok.index;

import java.util.List;
import java.util.UUID;
import kr.ddokddok.index.dto.IdOccurrenceResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class IndexController {

    private final IdIndexQueryService idIndexQueryService;

    @GetMapping("/api/deliverables/{deliverableId}/id-occurrences")
    public List<IdOccurrenceResponse> byDeliverable(@PathVariable UUID deliverableId) {
        return idIndexQueryService.byDeliverable(deliverableId);
    }

    @GetMapping("/api/projects/{projectId}/id-index")
    public List<IdOccurrenceResponse> byProjectAndIdValue(@PathVariable UUID projectId,
                                                            @RequestParam String idValue) {
        return idIndexQueryService.byProjectAndIdValue(projectId, idValue);
    }
}
