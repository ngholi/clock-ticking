package com.linhnh35.clockticking;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@EnabledIfDockerAvailable
@Import(TestcontainersConfiguration.class)
@SpringBootTest
class ClockTickingApplicationTests {

    @Test
    void contextLoads() {
    }

}
