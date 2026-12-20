package com.project.vdu.bird.rarity.controller;

import com.project.vdu.bird.Bird;
import com.project.vdu.bird.BirdRepository;
import com.project.vdu.bird.rarity.BirdRarity;
import com.project.vdu.bird.rarity.BirdRarityRepository;
import com.project.vdu.bird.rarity.BirdRarityStatus;
import com.project.vdu.bird.rarity.BirdSeason;
import com.project.vdu.bird.rarity.dto.BirdCatalogResponse;
import com.project.vdu.bird.rarity.dto.BirdRarityResponse;
import com.project.vdu.region.Region;
import com.project.vdu.region.RegionRepository;
import com.project.vdu.security.service.JwtService;
import com.project.vdu.user.User;
import com.project.vdu.user.UserRepository;
import com.project.vdu.user.UserRole;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:bird-rarity-api-tests;DB_CLOSE_DELAY=-1",
		"spring.datasource.username=sa",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.flyway.placeholders.bird-name-pattern-ops=",
		"app.security.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
		"app.security.jwt.expiration=PT1H"
})
@AutoConfigureMockMvc
class BirdRarityControllerTests {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private BirdRepository birdRepository;

	@Autowired
	private BirdRarityRepository rarityRepository;

	@Autowired
	private RegionRepository regionRepository;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private JwtService jwtService;

	@Autowired
	private ObjectMapper objectMapper;

	@BeforeEach
	void clearRarities() {
		rarityRepository.deleteAllInBatch();
	}

	@Test
	void catalogAggregatesCommonUncommonAndRareWithoutChangingPublicResponse() throws Exception {
		User admin = createUser(UserRole.ADMIN);
		String token = bearerToken(admin);
		Bird common = createBird();
		Bird uncommon = createBird();
		Bird rare = createBird();
		Region region = firstRegion();
		Region anotherRegion = anotherRegion(region);

		createRare(rare);
		createUncommon(uncommon, region, BirdSeason.SPRING);
		createUncommon(rare, region, BirdSeason.SUMMER);
		createUncommon(uncommon, anotherRegion, BirdSeason.WINTER);

		MvcResult catalogResult = mockMvc.perform(get("/api/birds/catalog")
						.header("Authorization", token))
				.andExpect(status().isOk())
				.andReturn();
		BirdCatalogResponse[] catalog = objectMapper.readValue(
				catalogResult.getResponse().getContentAsString(), BirdCatalogResponse[].class);
		assertThat(catalog)
				.anySatisfy(item -> assertThat(item)
						.extracting(BirdCatalogResponse::id, BirdCatalogResponse::rarityStatus)
						.containsExactly(common.getId(), "COMMON"))
				.anySatisfy(item -> assertThat(item)
						.extracting(BirdCatalogResponse::id, BirdCatalogResponse::rarityStatus)
						.containsExactly(uncommon.getId(), "UNCOMMON"))
				.anySatisfy(item -> assertThat(item)
						.extracting(BirdCatalogResponse::id, BirdCatalogResponse::rarityStatus)
						.containsExactly(rare.getId(), "RARE"));

		MvcResult publicResult = mockMvc.perform(get("/api/birds"))
				.andExpect(status().isOk())
				.andReturn();
		String publicBody = publicResult.getResponse().getContentAsString();
		assertThat(publicBody).contains("\"nameUk\"").contains("\"nameLatin\"");
		assertThat(publicBody).doesNotContain("rarityStatus", "COMMON", "UNCOMMON", "RARE");

		mockMvc.perform(get("/api/birds/catalog"))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(get("/api/birds/catalog")
						.header("Authorization", bearerToken(createUser(UserRole.USER))))
				.andExpect(status().isForbidden());
	}

	@Test
	void rarityRecordsSupportCreateUpdateDeleteAndPreserveUniqueRules() throws Exception {
		User admin = createUser(UserRole.ADMIN);
		String token = bearerToken(admin);
		Bird bird = createBird();
		Region region = firstRegion();
		Region anotherRegion = anotherRegion(region);
		String path = "/api/birds/" + bird.getId() + "/rarities";
		MvcResult emptyResult = mockMvc.perform(get(path).header("Authorization", token))
				.andExpect(status().isOk())
				.andReturn();
		assertThat(objectMapper.readValue(emptyResult.getResponse().getContentAsString(), BirdRarityResponse[].class))
				.isEmpty();

		MvcResult rareResult = mockMvc.perform(post(path)
						.header("Authorization", token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"status\":\"RARE\"}"))
				.andExpect(status().isCreated())
				.andReturn();
		BirdRarityResponse rare = objectMapper.readValue(
				rareResult.getResponse().getContentAsString(), BirdRarityResponse.class);
		assertThat(rare.status()).isEqualTo(BirdRarityStatus.RARE);
		assertThat(rare.regionId()).isNull();
		assertThat(rare.season()).isNull();
		mockMvc.perform(put(path + "/" + rare.id())
						.header("Authorization", token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"status\":\"RARE\"}"))
				.andExpect(status().isOk());

		mockMvc.perform(post(path)
						.header("Authorization", token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"status\":\"RARE\"}"))
				.andExpect(status().isConflict());
		mockMvc.perform(put(path + "/" + rare.id())
						.header("Authorization", token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"status":"RARE","regionId":%d}
								""".formatted(region.getId())))
				.andExpect(status().isBadRequest());

		mockMvc.perform(post(path)
						.header("Authorization", token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"status\":\"UNCOMMON\"}"))
				.andExpect(status().isBadRequest());

		BirdRarityResponse spring = createUncommonThroughApi(
				token, path, region.getId(), BirdSeason.SPRING);
		mockMvc.perform(post(path)
						.header("Authorization", token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"status":"UNCOMMON","regionId":%d,"season":"SPRING"}
								""".formatted(region.getId())))
				.andExpect(status().isConflict());

		BirdRarityResponse summer = createUncommonThroughApi(
				token, path, region.getId(), BirdSeason.SUMMER);
		BirdRarityResponse otherRegion = createUncommonThroughApi(
				token, path, anotherRegion.getId(), BirdSeason.SPRING);
		assertThat(otherRegion.regionName()).isEqualTo(anotherRegion.getName());
		MvcResult recordsResult = mockMvc.perform(get(path).header("Authorization", token))
				.andExpect(status().isOk())
				.andReturn();
		assertThat(objectMapper.readValue(recordsResult.getResponse().getContentAsString(), BirdRarityResponse[].class))
				.hasSize(4);

		mockMvc.perform(put(path + "/" + spring.id())
						.header("Authorization", token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"status":"UNCOMMON","regionId":%d,"season":"SPRING"}
								""".formatted(region.getId())))
				.andExpect(status().isOk());

		mockMvc.perform(put(path + "/" + summer.id())
						.header("Authorization", token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"status":"UNCOMMON","regionId":%d,"season":"SPRING"}
								""".formatted(region.getId())))
				.andExpect(status().isConflict());

		mockMvc.perform(delete(path + "/" + rare.id())
						.header("Authorization", token))
				.andExpect(status().isNoContent());
		assertCatalogStatus(token, bird.getId(), "UNCOMMON");
		mockMvc.perform(delete(path + "/" + spring.id())
						.header("Authorization", token))
				.andExpect(status().isNoContent());
		mockMvc.perform(delete(path + "/" + summer.id())
						.header("Authorization", token))
				.andExpect(status().isNoContent());
		mockMvc.perform(delete(path + "/" + otherRegion.id())
						.header("Authorization", token))
				.andExpect(status().isNoContent());
		assertCatalogStatus(token, bird.getId(), "COMMON");
	}

	@Test
	void rarityEndpointsEnforceAdminAccessAndReturnNotFoundForMissingResources() throws Exception {
		Bird bird = createBird();
		User user = createUser(UserRole.USER);
		String path = "/api/birds/" + bird.getId() + "/rarities";
		String body = """
				{"status":"RARE"}
				""";

		mockMvc.perform(get(path)).andExpect(status().isUnauthorized());
		mockMvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(put(path + "/1").contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(delete(path + "/1")).andExpect(status().isUnauthorized());
		mockMvc.perform(get(path).header("Authorization", bearerToken(user)))
				.andExpect(status().isForbidden());
		mockMvc.perform(post(path)
						.header("Authorization", bearerToken(user))
						.contentType(MediaType.APPLICATION_JSON)
						.content(body))
				.andExpect(status().isForbidden());
		mockMvc.perform(put(path + "/1")
						.header("Authorization", bearerToken(user))
						.contentType(MediaType.APPLICATION_JSON)
						.content(body))
				.andExpect(status().isForbidden());
		mockMvc.perform(delete(path + "/1")
						.header("Authorization", bearerToken(user)))
				.andExpect(status().isForbidden());

		User admin = createUser(UserRole.ADMIN);
		String token = bearerToken(admin);
		mockMvc.perform(get("/api/birds/{birdId}/rarities", Long.MAX_VALUE)
						.header("Authorization", token))
				.andExpect(status().isNotFound());
		mockMvc.perform(post("/api/birds/{birdId}/rarities", bird.getId())
						.header("Authorization", token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"status":"UNCOMMON","regionId":%d,"season":"SPRING"}
								""".formatted(Long.MAX_VALUE)))
				.andExpect(status().isNotFound());
		mockMvc.perform(put(path + "/{rarityId}", Long.MAX_VALUE)
						.header("Authorization", token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(body))
				.andExpect(status().isNotFound());
		mockMvc.perform(delete(path + "/{rarityId}", Long.MAX_VALUE)
						.header("Authorization", token))
				.andExpect(status().isNotFound());

		Bird otherBird = createBird();
		BirdRarity rarity = rarityRepository.saveAndFlush(
				new BirdRarity(bird, BirdRarityStatus.RARE, null, null));
		mockMvc.perform(put("/api/birds/{birdId}/rarities/{rarityId}", otherBird.getId(), rarity.getId())
						.header("Authorization", token)
						.contentType(MediaType.APPLICATION_JSON)
						.content(body))
				.andExpect(status().isNotFound());
		mockMvc.perform(delete("/api/birds/{birdId}/rarities/{rarityId}", otherBird.getId(), rarity.getId())
						.header("Authorization", token))
				.andExpect(status().isNotFound());
	}

	@Test
	void databaseConstraintsRejectInvalidAndDuplicateRarityRows() {
		Bird bird = createBird();
		Region region = firstRegion();

		assertThatThrownBy(() -> rarityRepository.saveAndFlush(
				new BirdRarity(bird, BirdRarityStatus.UNCOMMON, null, null)))
				.isInstanceOf(RuntimeException.class);
		rarityRepository.saveAndFlush(new BirdRarity(bird, BirdRarityStatus.RARE, null, null));
		assertThatThrownBy(() -> rarityRepository.saveAndFlush(
				new BirdRarity(bird, BirdRarityStatus.RARE, null, null)))
				.isInstanceOf(RuntimeException.class);

		Bird otherBird = createBird();
		rarityRepository.saveAndFlush(new BirdRarity(
				otherBird, BirdRarityStatus.UNCOMMON, region, BirdSeason.AUTUMN));
		assertThatThrownBy(() -> rarityRepository.saveAndFlush(new BirdRarity(
				otherBird, BirdRarityStatus.UNCOMMON, region, BirdSeason.AUTUMN)))
				.isInstanceOf(RuntimeException.class);
	}

	private BirdRarityResponse createUncommonThroughApi(
			String token, String path, Long regionId, BirdSeason season) throws Exception {
		MvcResult result = mockMvc.perform(post(path)
						.header("Authorization", token)
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"status":"UNCOMMON","regionId":%d,"season":"%s"}
								""".formatted(regionId, season)))
				.andExpect(status().isCreated())
				.andReturn();
		return objectMapper.readValue(result.getResponse().getContentAsString(), BirdRarityResponse.class);
	}

	private void assertCatalogStatus(String token, Long birdId, String expectedStatus) throws Exception {
		MvcResult result = mockMvc.perform(get("/api/birds/catalog").header("Authorization", token))
				.andExpect(status().isOk())
				.andReturn();
		BirdCatalogResponse[] catalog = objectMapper.readValue(
				result.getResponse().getContentAsString(), BirdCatalogResponse[].class);
		assertThat(catalog)
				.filteredOn(item -> item.id().equals(birdId))
				.singleElement()
				.satisfies(item -> assertThat(item.rarityStatus()).isEqualTo(expectedStatus));
	}

	private Bird createBird() {
		String suffix = UUID.randomUUID().toString();
		return birdRepository.saveAndFlush(new Bird("Rarity bird " + suffix, "Rarityus avis " + suffix));
	}

	private Region firstRegion() {
		return regionRepository.findById(1L).orElseThrow();
	}

	private Region anotherRegion(Region region) {
		return regionRepository.findAll().stream()
				.filter(candidate -> !candidate.getId().equals(region.getId()))
				.findFirst()
				.orElseThrow();
	}

	private void createRare(Bird bird) {
		rarityRepository.saveAndFlush(new BirdRarity(bird, BirdRarityStatus.RARE, null, null));
	}

	private void createUncommon(Bird bird, Region region, BirdSeason season) {
		rarityRepository.saveAndFlush(new BirdRarity(bird, BirdRarityStatus.UNCOMMON, region, season));
	}

	private User createUser(UserRole role) {
		return userRepository.saveAndFlush(new User(
				role.name().toLowerCase() + "-" + UUID.randomUUID() + "@example.com",
				"password-hash",
				role));
	}

	private String bearerToken(User user) {
		return "Bearer " + jwtService.generateToken(user);
	}
}
