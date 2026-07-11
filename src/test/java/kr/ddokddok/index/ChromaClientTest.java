package kr.ddokddok.index;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class ChromaClientTest {

    private static final String COLLECTIONS_BASE =
            "http://localhost:8000/api/v2/tenants/default_tenant/databases/default_database/collections";

    @Test
    void upsertChunks_createsCollectionWhenMissing_thenUpserts() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        server.expect(requestTo(COLLECTIONS_BASE))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));

        server.expect(requestTo(COLLECTIONS_BASE))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.name", is("ddokddok_deliverables")))
                .andExpect(jsonPath("$.get_or_create", is(true)))
                .andRespond(withSuccess(
                        "{\"id\": \"col-123\", \"name\": \"ddokddok_deliverables\"}",
                        MediaType.APPLICATION_JSON));

        server.expect(requestTo(COLLECTIONS_BASE + "/col-123/upsert"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.ids[0]", is("d1::0")))
                .andExpect(jsonPath("$.documents[0]", is("청크 내용")))
                .andExpect(jsonPath("$.metadatas[0].teamId", is("t1")))
                .andRespond(withSuccess());

        ChromaProperties properties = new ChromaProperties("http://localhost:8000", "ddokddok", null, null);
        ChromaClient client = new ChromaClient(builder, properties);

        client.upsertChunks("ddokddok_deliverables", List.of("d1::0"), List.of(new float[] {0.1f, 0.2f}),
                List.of("청크 내용"), List.of(Map.of("teamId", "t1")));

        server.verify();
    }

    @Test
    void query_findsExistingCollectionInList_andParsesMatches() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();

        server.expect(requestTo(COLLECTIONS_BASE))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(
                        "[{\"id\": \"col-999\", \"name\": \"other\"},"
                                + "{\"id\": \"col-123\", \"name\": \"ddokddok_deliverables\"}]",
                        MediaType.APPLICATION_JSON));

        server.expect(requestTo(COLLECTIONS_BASE + "/col-123/query"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.n_results", is(3)))
                .andRespond(withSuccess(
                        "{\"ids\": [[\"d1::0\"]], \"documents\": [[\"내용\"]],"
                                + " \"metadatas\": [[{\"teamId\": \"t1\"}]], \"distances\": [[0.12]]}",
                        MediaType.APPLICATION_JSON));

        ChromaProperties properties = new ChromaProperties("http://localhost:8000", "ddokddok", null, null);
        ChromaClient client = new ChromaClient(builder, properties);

        List<ChromaClient.QueryMatch> matches = client.query("ddokddok_deliverables",
                new float[] {0.1f, 0.2f}, 3, Map.of("teamId", "t1"));

        org.assertj.core.api.Assertions.assertThat(matches).hasSize(1);
        org.assertj.core.api.Assertions.assertThat(matches.get(0).id()).isEqualTo("d1::0");
        org.assertj.core.api.Assertions.assertThat(matches.get(0).document()).isEqualTo("내용");
        org.assertj.core.api.Assertions.assertThat(matches.get(0).distance()).isEqualTo(0.12);

        server.verify();
    }
}
