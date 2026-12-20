package com.project.vdu.bird;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:bird-seed-tests;DB_CLOSE_DELAY=-1",
		"spring.datasource.username=sa",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.flyway.placeholders.bird-name-pattern-ops=",
		"app.security.jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
		"app.security.jwt.expiration=PT1H"
})
class BirdSeedDataTests {

	@Autowired
	private BirdRepository birdRepository;

	@Test
	void migrationImportsEveryBirdRecord() {
		assertThat(birdRepository.count()).isEqualTo(429);
		assertThat(birdRepository.findAll())
				.anySatisfy(bird -> {
					assertThat(bird.getNameUk()).isEqualTo("Орябок лісовий");
					assertThat(bird.getNameLatin()).isEqualTo("Tetrastes bonasia; Bonasa bonasia");
				});
	}
}
