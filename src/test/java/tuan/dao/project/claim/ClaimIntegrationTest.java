package tuan.dao.project.claim;

import com.redis.testcontainers.RedisContainer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import tuan.dao.project.campaign.Campaign;
import tuan.dao.project.campaign.CampaignService;
import tuan.dao.project.user.User;
import tuan.dao.project.user.UserService;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.concurrent.TimeUnit;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Testcontainers
class ClaimIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Container
    static RedisContainer redis = new RedisContainer("redis:7-alpine");

    @DynamicPropertySource
    static void configure(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.data.redis.host", redis::getHost);
        registry.add("spring.data.redis.port", () -> redis.getMappedPort(6379));
    }

    @Autowired MockMvc mockMvc;
    @Autowired CampaignService campaignService;
    @Autowired UserService userService;
    @Autowired ClaimRepository claimRepository;

    @BeforeEach
    void clean() {
        claimRepository.deleteAll();
    }

    @Test
    void submitClaim_returnsPending() throws Exception {
        Campaign campaign = campaignService.createCampaign("TEST_" + UUID.randomUUID(), 10);
        User user = userService.createUser("Alice", 500);

        mockMvc.perform(post("/api/v1/claims")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"userId":"%s","campaignId":"%s"}
                                """.formatted(user.getId(), campaign.getId())))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.data.status").value("PENDING"));
    }

    @Test
    void submitClaim_duplicateRejected() throws Exception {
        Campaign campaign = campaignService.createCampaign("TEST_" + UUID.randomUUID(), 10);
        User user = userService.createUser("Alice", 500);
        String body = """
                {"userId":"%s","campaignId":"%s"}
                """.formatted(user.getId(), campaign.getId());

        mockMvc.perform(post("/api/v1/claims")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isAccepted());

        mockMvc.perform(post("/api/v1/claims")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void claimProcessor_approvesClaimAndAssignsVoucher() throws Exception {
        Campaign campaign = campaignService.createCampaign("TEST_" + UUID.randomUUID(), 5);
        User user = userService.createUser("Alice", 500);

        String response = mockMvc.perform(post("/api/v1/claims")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"userId":"%s","campaignId":"%s"}
                                """.formatted(user.getId(), campaign.getId())))
                .andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();

        String claimId = com.jayway.jsonpath.JsonPath.read(response, "$.data.claimId");

        await().atMost(3, TimeUnit.SECONDS).untilAsserted(() ->
                mockMvc.perform(get("/api/v1/claims/" + claimId))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.data.status").value("APPROVED"))
                        .andExpect(jsonPath("$.data.voucherCode").exists())
        );
    }

    @Test
    void noOverselling_underConcurrentLoad() throws Exception {
        int capacity = 5;
        int totalUsers = 20;
        Campaign campaign = campaignService.createCampaign("TEST_" + UUID.randomUUID(), capacity);

        List<UUID> userIds = new ArrayList<>();
        for (int i = 0; i < totalUsers; i++) {
            userIds.add(userService.createUser("User" + i, i * 10).getId());
        }

        ExecutorService executor = Executors.newFixedThreadPool(totalUsers);
        CountDownLatch latch = new CountDownLatch(1);
        AtomicInteger accepted = new AtomicInteger();

        for (UUID userId : userIds) {
            executor.submit(() -> {
                try {
                    latch.await();
                    String body = """
                            {"userId":"%s","campaignId":"%s"}
                            """.formatted(userId, campaign.getId());
                    int status = mockMvc.perform(post("/api/v1/claims")
                                    .contentType(MediaType.APPLICATION_JSON).content(body))
                            .andReturn().getResponse().getStatus();
                    if (status == 202) {
                        accepted.incrementAndGet();
                    }
                } catch (Exception ignored) {}
            });
        }

        latch.countDown();
        executor.shutdown();
        executor.awaitTermination(10, TimeUnit.SECONDS);

        // Wait for processor to finish all claims
        await().atMost(5, TimeUnit.SECONDS).untilAsserted(() -> {
            List<Claim> all = claimRepository.findAll();
            long pending = all.stream().filter(c -> c.getStatus() == ClaimStatus.PENDING).count();
            assertThat(pending).isZero();
        });

        List<Claim> all = claimRepository.findAll();
        long approved = all.stream().filter(c -> c.getStatus() == ClaimStatus.APPROVED).count();
        long rejected = all.stream().filter(c -> c.getStatus() == ClaimStatus.REJECTED).count();

        assertThat(approved).isEqualTo(capacity);             // exactly capacity approved, no more
        assertThat(rejected).isEqualTo(totalUsers - capacity); // the rest are rejected
    }

    @Test
    void priorityOrdering_highLoyaltyPointsWinsWhenCapacityLimited() throws Exception {
        // capacity=1: only the highest-loyalty user should be approved
        Campaign campaign = campaignService.createCampaign("TEST_" + UUID.randomUUID(), 1);

        User lowUser  = userService.createUser("LowUser",  100);
        User highUser = userService.createUser("HighUser", 900);
        User midUser  = userService.createUser("MidUser",  500);

        // Submit all three simultaneously via a latch
        ExecutorService executor = Executors.newFixedThreadPool(3);
        CountDownLatch latch = new CountDownLatch(1);
        Map<String, String> claimIds = new ConcurrentHashMap<>();

        for (Map.Entry<String, UUID> entry : Map.of(
                "low",  lowUser.getId(),
                "high", highUser.getId(),
                "mid",  midUser.getId()
        ).entrySet()) {
            executor.submit(() -> {
                try {
                    latch.await();
                    String body = """
                            {"userId":"%s","campaignId":"%s"}
                            """.formatted(entry.getValue(), campaign.getId());
                    String response = mockMvc.perform(post("/api/v1/claims")
                                    .contentType(MediaType.APPLICATION_JSON).content(body))
                            .andReturn().getResponse().getContentAsString();
                    String claimId = com.jayway.jsonpath.JsonPath.read(response, "$.data.claimId");
                    claimIds.put(entry.getKey(), claimId);
                } catch (Exception ignored) {}
            });
        }

        latch.countDown();
        executor.shutdown();
        executor.awaitTermination(5, TimeUnit.SECONDS);

        // Wait for all claims to be processed
        await().atMost(5, TimeUnit.SECONDS).untilAsserted(() -> {
            List<Claim> all = claimRepository.findAll();
            long pending = all.stream().filter(c -> c.getStatus() == ClaimStatus.PENDING).count();
            assertThat(pending).isZero();
        });

        // HighUser (900 pts) must be APPROVED; others must be REJECTED
        Claim highClaim = claimRepository.findById(UUID.fromString(claimIds.get("high"))).orElseThrow();
        Claim lowClaim  = claimRepository.findById(UUID.fromString(claimIds.get("low"))).orElseThrow();
        Claim midClaim  = claimRepository.findById(UUID.fromString(claimIds.get("mid"))).orElseThrow();

        assertThat(highClaim.getStatus()).isEqualTo(ClaimStatus.APPROVED);
        assertThat(lowClaim.getStatus()).isEqualTo(ClaimStatus.REJECTED);
        assertThat(midClaim.getStatus()).isEqualTo(ClaimStatus.REJECTED);
    }
}
