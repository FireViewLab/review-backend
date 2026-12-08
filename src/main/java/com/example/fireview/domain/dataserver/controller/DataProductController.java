package com.example.fireview.domain.dataserver.controller;

import com.example.fireview.domain.dataserver.DataServerProductKey;
import com.example.fireview.domain.dataserver.dto.response.DataProductResponse;
import com.example.fireview.domain.dataserver.service.DataProductService;
import com.example.fireview.domain.dataserver.service.DataProductTagService;
import com.example.fireview.global.exception.CustomException;
import com.example.fireview.global.exception.ErrorCode;
import com.example.fireview.global.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * Data 서버 기반 상품 조회 (v2).
 *
 * <p>기존 {@code /api/products/**} 와 **병행 운영**한다. 한 번에 바꾸면 되돌릴 수 없으므로
 * 프론트가 화면 단위로 옮긴다. 기존 경로는 Spring DB 의 더미를 계속 내려준다.
 */
@Tag(name = "상품 (Data 서버)", description = "Data 서버 기반 상품·리뷰 조회. 기존 /api/products 를 대체할 경로")
@RestController
@RequestMapping("/api/v2/products")
@RequiredArgsConstructor
public class DataProductController {

    private final DataProductService dataProductService;
    private final DataProductTagService dataProductTagService;

    /**
     * 상품 상세 + 리뷰 첫 페이지
     * GET /api/v2/products/{platform}/{productId}
     */
    @Operation(summary = "상품 상세 조회 (Data 서버)", description = """
            Data 서버가 소유한 상품과 리뷰를 가져온다. Spring 은 조합만 한다.

            **`collectionStatus` 로 화면을 가른다.** 이 값을 무시하면 사용자가 빈 화면을 보고
            고장났다고 느낀다.

            | collectionStatus | HTTP | product | 화면 |
            |---|---|---|---|
            | `FRESH` | 200 | 있음 | 그대로 표시 |
            | `STALE` | 200 | 있음 | 그대로 표시. `job` 이 `pending`/`running` 일 때만 갱신 대기 표시 |
            | `QUEUED` | 200 | **null** | 로딩 화면. `job.id` 로 완료를 기다린다 |
            | `UNAVAILABLE` | 200 | **null** | 오류 안내. 상품이 없는 게 아니라 못 가져온 것 |

            처음 보는 상품은 **반드시 `QUEUED` 를 한 번 거친다.** Data 서버가 그때 수집을
            시작하므로, 로딩 화면 없이 바로 상세를 열면 빈 화면이 된다.

            `STALE` 은 실패가 아니다. 쓸 수 있는 데이터가 들어 있고, 최신을 기다리면 화면이
            크롤링 속도에 묶인다.
            `STALE` 은 갱신 진행을 뜻하지 않는다. Data 서버에서 수집을 멈추면 `job` 이 null 일 수 있다.
            이때 저장된 상품과 리뷰를 표시하고 폴링하지 않는다. `job.status=failed` 면 `lastError` 를 안내한다.
            신선도는 Data 서버가 상품·리뷰의 마지막 수집 시각을 각각 판단한다. 상품의
            `lastCollectedAt` 이 최근이어도 리뷰가 오래됐으면 `STALE` 일 수 있다.

            **`springProductId` 는 null 일 수 있다.** 찜·장바구니에 쓸 Spring 쪽 번호인데,
            아직 아무도 찜하지 않은 상품은 번호가 없다. 상품을 열어보기만 해도 번호를 만들면
            빈 행이 계속 쌓이므로 그렇게 하지 않는다.

            **신뢰도 분석은 리뷰마다 붙는다.** `analysisStatus` 가 `DONE` 일 때만 리뷰별
            `rti`·`level`·`reasons` 가 채워지고, 그 밖에는 `rti`·`level` 이 null, `reasons` 가
            빈 배열이다. `DONE` 이어도 계산 불가인 리뷰는 null 이다. `level` 은 `safe`/`warn`/`danger`
            원문 그대로다. 진행 상태는 `analysisStatus` 로 늘 오고, 모르면 `UNAVAILABLE` 이다.
            `analysis` 는 결과가 있을 때(`DONE`)만 객체이고 그 밖에는 null 이다
            (`analysis != null` = 결과 있음, 기존 뜻 그대로).
            **상품 단위 평균 RTI·등급은 아직 없다.** 리뷰 한 페이지 값으로 평균을 내지 말 것.

            리뷰는 cursor 페이지네이션이다. 응답의 `reviews.nextCursor` 를 다음 요청의
            `cursor` 에 그대로 넣는다. null 이면 마지막 페이지다.
            """)
    @GetMapping("/{platform}/{productId}")
    public ApiResponse<DataProductResponse> getProduct(
            @PathVariable String platform,
            @PathVariable String productId,
            @RequestParam(required = false) String cursor) {

        if (platform.isBlank() || productId.isBlank()) {
            throw new CustomException(ErrorCode.INVALID_INPUT);
        }
        return ApiResponse.success(dataProductService.getProduct(platform, productId, cursor));
    }

    /**
     * 번호표 발급 (찜·장바구니 연결용)
     * POST /api/v2/products/{platform}/{productId}/tag
     */
    @Operation(summary = "번호표 발급", description = """
            Data 서버 상품을 **찜·장바구니에 쓸 수 있는 Spring 상품 번호**로 바꾼다.

            찜·장바구니 API 는 Spring 의 `productId`(Long)를 받는데, Data 서버 상품은
            `(platform, productId)` 로 식별된다. 그 사이를 잇는 번호를 여기서 발급한다.

            **흐름**
            1. 사용자가 찜 버튼을 누른다
            2. `POST /api/v2/products/kurly/1000146248/tag` → `{ "springProductId": 1234 }`
            3. 기존 `POST /api/wishlist/1234` 호출

            **여러 번 불러도 안전하다.** 같은 상품이면 늘 같은 번호가 나온다.
            이미 번호가 있으면 Data 서버를 부르지 않아 빠르다.

            상품 상세 응답의 `springProductId` 가 이미 있으면 이 호출을 건너뛰어도 된다.

            | 응답 | 상황 |
            |---|---|
            | `200` | 발급 완료 |
            | `409 PRODUCT_NOT_COLLECTED` | 아직 수집 전. 수집이 끝나야 번호를 줄 수 있다 |
            | `503 DATA_SERVER_UNAVAILABLE` | Data 서버에 닿지 못함 |

            `409` 는 상품이 없다는 뜻이 **아니다.** 상세 조회로 `job` 을 확인하고
            수집이 끝난 뒤 다시 부르면 된다.
            """)
    @PostMapping("/{platform}/{productId}/tag")
    public ApiResponse<ProductTagResponse> issueTag(
            @PathVariable String platform,
            @PathVariable String productId) {

        if (platform.isBlank() || productId.isBlank()) {
            throw new CustomException(ErrorCode.INVALID_INPUT);
        }
        var product = dataProductTagService.resolveOrCreate(
                new DataServerProductKey(platform, productId));
        return ApiResponse.success("번호표가 발급되었습니다.",
                new ProductTagResponse(product.getId(), product.dataServerExternalId(), product.getName()));
    }

    /**
     * @param springProductId 찜·장바구니 API 에 그대로 넣는 값
     */
    public record ProductTagResponse(Long springProductId, String externalId, String name) {}

    /**
     * 수집 job 상태
     * GET /api/v2/products/collection-jobs/{jobId}
     */
    @Operation(summary = "수집 job 상태 조회", description = """
            `collectionStatus=QUEUED` 를 받았을 때 `job.id` 로 완료를 기다린다.

            `status` 가 `succeeded` 또는 `partial` 이 되면 상품 상세를 다시 호출한다.
            `partial` 은 상품만 수집되고 리뷰가 실패한 상태다 — 상품은 보여줄 수 있다.
            `failed` 면 재시도해도 같을 가능성이 높으므로 `lastError` 를 안내한다.

            폴링 간격은 2~3초를 권한다. 크롤링이라 수 초~수십 초가 걸린다.
            """)
    @GetMapping("/collection-jobs/{jobId}")
    public ApiResponse<DataProductResponse.CollectionJobStatus> getJob(@PathVariable long jobId) {
        return ApiResponse.success(dataProductService.getJob(jobId)
                .orElseThrow(() -> new CustomException(ErrorCode.PRODUCT_NOT_FOUND)));
    }
}
