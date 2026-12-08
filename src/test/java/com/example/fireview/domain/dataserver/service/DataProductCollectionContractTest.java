package com.example.fireview.domain.dataserver.service;

import com.example.fireview.domain.dataserver.client.DataServerClient;
import com.example.fireview.domain.dataserver.dto.response.CollectionStatus;
import com.example.fireview.domain.product.repository.ProductRepository;
import com.example.fireview.domain.reviewsummary.service.ProductReviewSummaryService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.springframework.test.web.client.ExpectedCount.times;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/** #274: 수집 작업과 신선도는 Data 서버가 소유한다. 실제 HTTP 응답 역직렬화부터 확인한다. */
class DataProductCollectionContractTest {

    private MockRestServiceServer server;
    private DataProductService service;

    @BeforeEach
    void setUp() {
        RestTemplate restTemplate = new RestTemplate();
        server = MockRestServiceServer.bindTo(restTemplate).build();
        service = new DataProductService(
                new DataServerClient(restTemplate, "https://data.test", "internal-token", 20),
                mock(ProductRepository.class), mock(ProductTagRegistry.class),
                mock(ProductReviewSummaryService.class));
    }

    @AfterEach
    void verifyRequests() {
        server.verify();
    }

    @ParameterizedTest
    @ValueSource(strings = {"pending", "running"})
    void 반복_상세_조회는_Data가_반환한_같은_활성_job을_전달한다(String status) {
        server.expect(times(3), requestTo("https://data.test/api/v1/kurly/products/123?limit=20"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("X-Internal-Token", "internal-token"))
                .andRespond(withSuccess(productBody("stale", """
                        {"id":220801,"platform":"kurly","product_id":"123",
                         "status":"%s","product_status":"pending","review_status":"pending"}
                        """.formatted(status)), MediaType.APPLICATION_JSON));

        for (int i = 0; i < 3; i++) {
            var response = service.getProduct("kurly", "123", null);

            assertThat(response.collectionStatus()).isEqualTo(CollectionStatus.STALE);
            assertThat(response.product().externalId()).isEqualTo("kurly-123");
            assertThat(response.job().id()).isEqualTo(220801L);
            assertThat(response.job().status()).isEqualTo(status);
        }
    }

    @Test
    void 수집이_정지되어_job이_없어도_STALE_상품과_리뷰를_전달한다() {
        server.expect(requestTo("https://data.test/api/v1/kurly/products/123?limit=20"))
                .andRespond(withSuccess(productBody("stale", "null"), MediaType.APPLICATION_JSON));

        var response = service.getProduct("kurly", "123", null);

        assertThat(response.collectionStatus()).isEqualTo(CollectionStatus.STALE);
        assertThat(response.product().name()).isEqualTo("저장 상품");
        assertThat(response.reviews().items()).hasSize(1);
        assertThat(response.reviews().items().get(0).content()).isEqualTo("저장 리뷰");
        assertThat(response.job()).isNull();
    }

    @Test
    void Data가_신선하다고_판단하면_FRESH이고_job은_없다() {
        server.expect(requestTo("https://data.test/api/v1/kurly/products/123?limit=20"))
                .andRespond(withSuccess(productBody("fresh", "null"), MediaType.APPLICATION_JSON));

        var response = service.getProduct("kurly", "123", null);

        assertThat(response.collectionStatus()).isEqualTo(CollectionStatus.FRESH);
        assertThat(response.product()).isNotNull();
        assertThat(response.job()).isNull();
    }

    @Test
    void 실패한_job은_대기_상태로_바꾸지_않고_오류와_함께_전달한다() {
        server.expect(requestTo("https://data.test/api/v1/jobs/220801"))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess("""
                        {"id":220801,"platform":"kurly","product_id":"123",
                         "status":"failed","product_status":"failed","review_status":"failed",
                         "last_error":"collection timeout"}
                        """, MediaType.APPLICATION_JSON));

        var job = service.getJob(220801).orElseThrow();

        assertThat(job.status()).isEqualTo("failed");
        assertThat(job.productStatus()).isEqualTo("failed");
        assertThat(job.reviewStatus()).isEqualTo("failed");
        assertThat(job.lastError()).isEqualTo("collection timeout");
    }

    private static String productBody(String status, String job) {
        return """
                {"status":"%s",
                 "product":{"platform":"kurly","product_id":"123","name":"저장 상품",
                            "url":"https://kurly.com/goods/123"},
                 "reviews":{"items":[{"review_id":"r1","content":"저장 리뷰"}],"next_cursor":null},
                 "job":%s}
                """.formatted(status, job);
    }
}
